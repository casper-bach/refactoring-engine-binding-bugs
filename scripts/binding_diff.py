#!/usr/bin/env python3
"""Binding diff: does every name still refer to the same declaration after a refactoring?

For a case folder with before/ and after/ Java code and a hand-written pairs.txt, this
script asks the Java compiler (through BindingDump.java) which declaration every name
refers to, in both versions, and compares the two for every pair of names that
correspond. It reports each name that now refers to a different declaration, or to the
same member on a different object, and each method that now overrides something else
(or nothing, or something where it overrode nothing before).

Which name corresponds to which is not guessed. It comes from two simple rules and from
pairs.txt (see scripts/README.md):
  - A declaration with the same kind, name and signature under the counterpart of its
    owner (an anonymous class: the same supertype) is its own counterpart, if it is the
    only candidate. Others (renamed, moved) are given in pairs.txt.
  - Within a pair of corresponding methods (or classes), lines that are identical once
    declared renames are applied are paired, and their names paired in order.
  - All other pairs of names are given in pairs.txt. Names not paired by either are
    listed as not compared.
If the case has a correct/ folder, it is checked against before/ too, using
pairs-correct.txt.

Usage:  python3 scripts/binding_diff.py examples/                 # every case in a folder
        python3 scripts/binding_diff.py examples/idea-83831-rename-method
        python3 scripts/binding_diff.py -v ...                    # also list every pair and every name not compared
        python3 scripts/binding_diff.py --list my-case/before     # list declarations, to write pairs.txt
        python3 scripts/binding_diff.py --cp lib.jar my-case      # code that needs libraries
Requires Python 3.8+ and a JDK (17 or later) with `java` on the path.
"""
import difflib
import json
import os
import re
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))

TOKEN = re.compile(r'''
    (?P<ws>\s+) | (?P<lc>//[^\n]*) | (?P<bc>/\*.*?\*/) |
    (?P<tb>"""[\s\S]*?""") |
    (?P<str>"(?:\\.|[^"\\])*") | (?P<chr>'(?:\\.|[^'\\])+') |
    (?P<id>(?:[^\W\d]|\$)(?:\w|\$)*) |
    (?P<num>\d[\w.]*) |
    (?P<op>>>>=|<<=|>>=|->|::|\+\+|--|&&|\|\||==|!=|<=|>=|\+=|-=|\*=|/=|%=|&=|\|=|\^=|\.\.\.|.)
''', re.S | re.X)

TYPE_KINDS = {"CLASS", "INTERFACE", "ENUM", "RECORD", "ANNOTATION_TYPE"}
EXEC_KINDS = {"METHOD", "CONSTRUCTOR"}
KEYWORDS = ("this", "super")


def group(kind):
    return "type" if kind in TYPE_KINDS else "exec" if kind in EXEC_KINDS else "var"


class CaseError(Exception):
    pass


class Side:
    """One version: its tokens, declarations and references, as javac resolved them."""

    def __init__(self, folder, javac_options=()):
        env = dict(os.environ, JAVA_TOOL_OPTIONS="", _JAVA_OPTIONS="")
        try:
            out = subprocess.run(["java", os.path.join(HERE, "BindingDump.java"), folder, *javac_options],
                                 capture_output=True, text=True, encoding="utf-8", env=env)
        except FileNotFoundError:
            raise SystemExit("The binding diff needs a JDK 17 or later, but `java` was not found on the path.")
        if out.returncode != 0:
            raise SystemExit(f"BindingDump failed on {folder}:\n{out.stderr}")
        data = json.loads(out.stdout)
        self.errors = data["errors"]
        self.files = data["files"]
        self.toks, self.at = [], {}
        for fname in sorted(self.files):
            src = self.files[fname]
            u16, last = 0, 0           # javac counts positions in UTF-16 units
            for mt in TOKEN.finditer(src):
                u16 += len(src[last:mt.start()].encode("utf-16-le")) // 2
                last = mt.start()
                if mt.lastgroup in ("ws", "lc", "bc"):
                    continue
                self.at[(fname, u16)] = len(self.toks)
                self.toks.append({"text": mt.group(), "file": fname, "u16": u16,
                                  "line": src.count("\n", 0, mt.start()) + 1})
        self.decls = {d["id"]: d for d in data["decls"]}
        self.decl_at, self.ref_at = {}, {}
        for d in data["decls"]:
            i = self.at.get((d["file"], d["pos"]))
            if i is not None:
                self.decl_at.setdefault(i, d["id"])
        for r in data["refs"]:
            i = self.at.get((r["file"], r["pos"]))
            if i is not None and i not in self.decl_at:
                self.ref_at.setdefault(i, r)
        # The innermost class or method around each token.
        self.unit_of = ["root"] * len(self.toks)
        units = []
        for d in data["decls"]:
            if group(d["kind"]) in ("type", "exec") and d.get("start", -1) >= 0:
                span = [k for k, t in enumerate(self.toks)
                        if t["file"] == d["file"] and d["start"] <= t["u16"] < d["end"]]
                if span:
                    units.append((len(span), d["id"], span))
        for _, ident, span in sorted(units, reverse=True):
            for k in span:
                self.unit_of[k] = ident
        self.by_desc = {}
        for d in data["decls"]:
            self.by_desc.setdefault(d["desc"], []).append(d["id"])

    def desc(self, ident):
        if ident is None:
            return "?"
        if ident.startswith("ctor:"):
            return "the default constructor of " + self.desc(ident[5:])
        if ident.startswith("lib:"):
            return ident[4:]
        return self.decls[ident]["desc"]

    def owner(self, ident):
        d = self.decls.get(ident)
        return d["owner"] if d else None

    def ident_at(self, i):
        if i in self.decl_at:
            return self.decl_at[i]
        r = self.ref_at.get(i)
        return r["decl"] if r and r["kind"] == "name" else None

    def find_decl(self, text, where):
        ids = self.by_desc.get(text.strip(), [])
        if len(ids) != 1:
            raise CaseError(f"{where}: no single declaration described as '{text.strip()}' "
                            f"(found {len(ids)}; run with --list to see the descriptions)")
        return ids[0]

    def find_name(self, spec, where):
        """`[File.java:]line:name[#k]` -> token index of the k-th occurrence (default 1)."""
        mt = re.fullmatch(r"\s*(?:([\w/.$-]+\.java):)?(\d+):([^\s#]+)(?:#(\d+))?\s*", spec)
        if not mt:
            raise CaseError(f"{where}: cannot read '{spec.strip()}' (expected line:name or line:name#k)")
        fname, line, name, k = mt.group(1), int(mt.group(2)), mt.group(3), int(mt.group(4) or 1)
        if fname is None:
            if len(self.files) != 1:
                raise CaseError(f"{where}: several files; write File.java:{line}:{name}")
            fname = next(iter(self.files))
        hits = [i for i, t in enumerate(self.toks) if t["file"] == fname and t["line"] == line and t["text"] == name]
        if len(hits) < k:
            raise CaseError(f"{where}: no occurrence #{k} of '{name}' on line {line} of {fname}")
        i = hits[k - 1]
        if i not in self.ref_at:
            raise CaseError(f"{where}: '{name}' on line {line} is not a name that refers to a declaration")
        return i

    def scope_level(self, ref, decl):
        """How far out from the reference `decl` is found: 0 = innermost scope."""
        d = self.decls.get(decl)
        if d is None:
            return 999
        chain, x = [], ref["method"]
        while x in self.decls:
            chain.append(x)
            x = self.decls[x]["owner"]
        for n, s in enumerate(chain):
            if s == d["owner"]:
                return n
            sd = self.decls[s]
            if sd["kind"] in TYPE_KINDS and d["owner"] in sd.get("supers", []):
                return n + 0.5
        return 998


def read_pairs(path):
    decls, names = [], []
    if not os.path.exists(path):
        return decls, names
    for n, raw in enumerate(open(path, encoding="utf-8"), 1):
        # Comments: a line starting with '#', or ' # ' and what follows (name#k is not a comment).
        line = re.sub(r"\s#\s.*$", "", raw).strip()
        if not line or line.startswith("#"):
            continue
        where = f"{os.path.basename(path)} line {n}"
        kind, _, rest = line.partition(" ")
        if "->" not in rest or kind not in ("decl", "name"):
            raise CaseError(f"{where}: expected 'decl <before> -> <after>' or 'name <before> -> <after>'")
        left, right = rest.split("->", 1)
        (decls if kind == "decl" else names).append((left, right, where))
    return decls, names


def counterparts(B, A, explicit):
    """Rule 1: declarations given in pairs.txt; otherwise the same kind, name and signature
    under the counterpart of the owner (an anonymous class: the same supertype), if there is
    exactly one such candidate."""
    m = dict(explicit)
    taken = set(m.values())
    by_key = {}
    for d in A.decls.values():
        by_key.setdefault((group(d["kind"]), d["name"], d["sig"], d["owner"]), []).append(d["id"])

    def depth(ident):
        n = 0
        while ident in B.decls:
            ident, n = B.decls[ident]["owner"], n + 1
        return n

    def anon_type(d):        # "anonymous Runnable": an anonymous class is known by its supertype
        return d["desc"].split(" in ")[0]

    for d in sorted(B.decls.values(), key=lambda d: depth(d["id"])):
        if d["id"] in m:
            continue
        o = d["owner"]
        o_after = m.get(o) if o in B.decls else o
        if d["name"] == "":
            cands = [c["id"] for c in A.decls.values() if c["name"] == "" and c["owner"] == o_after
                     and anon_type(c) == anon_type(d) and c["id"] not in taken]
        else:
            cands = [c for c in by_key.get((group(d["kind"]), d["name"], d["sig"], o_after), []) if c not in taken]
        if len(cands) == 1:
            m[d["id"]] = cands[0]
            taken.add(cands[0])
    return m


def expected_decl(m, ident):
    if ident.startswith("lib:"):
        return ident
    if ident.startswith("ctor:"):
        c = ident[5:]
        return "ctor:" + (c if c.startswith("lib:") else m.get(c, ""))
    return m.get(ident)


def unchanged_lines(B, A, m):
    """Rule 2: in corresponding methods (or classes), identical lines -> names paired in order."""
    def lines(side, rename):
        out = {}
        for i, t in enumerate(side.toks):
            ident, text = side.ident_at(i), t["text"]
            if rename and ident in side.decls and ident in m and text == side.decls[ident]["name"]:
                text = A.decls[m[ident]]["name"]
            key = (side.unit_of[i], t["file"], t["line"])
            out.setdefault(key, []).append((i, text))
        per_unit = {}
        for (unit, f, line), toks in sorted(out.items(), key=lambda kv: (kv[0][1], kv[0][2])):
            per_unit.setdefault(unit, []).append(toks)
        return per_unit

    lb, la = lines(B, True), lines(A, False)
    pairs = []
    for ub, blines in lb.items():
        ua = "root" if ub == "root" else m.get(ub)
        alines = la.get(ua)
        if not alines:
            continue
        sm = difflib.SequenceMatcher(None, [" ".join(x for _, x in l) for l in blines],
                                     [" ".join(x for _, x in l) for l in alines], autojunk=False)
        for tag, i1, i2, j1, j2 in sm.get_opcodes():
            if tag != "equal":
                continue
            for bl, al in zip(blines[i1:i2], alines[j1:j2]):
                for (i, _), (j, _) in zip(bl, al):
                    if i in B.ref_at and j in A.ref_at:
                        pairs.append((i, j))
    return pairs


def diff(case, after_name="after", pairs_name="pairs.txt", javac_options=()):
    B = Side(os.path.join(case, "before"), javac_options)
    A = Side(os.path.join(case, after_name), javac_options)
    if B.errors or A.errors:
        return {"errors": B.errors + A.errors}
    decl_lines, name_lines = read_pairs(os.path.join(case, pairs_name))
    explicit = {B.find_decl(l, w): A.find_decl(r, w) for l, r, w in decl_lines}
    m = counterparts(B, A, explicit)

    pairs = {}
    for i, j in unchanged_lines(B, A, m):
        pairs[(i, j)] = "unchanged line"
    for l, r, w in name_lines:
        pairs[(B.find_name(l, w), A.find_name(r, w))] = pairs_name

    def expected_class(rb, ra, cls):
        # If the method containing the name was moved to another class, `this` moves with it.
        if cls == B.owner(rb["method"]) and m.get(rb["method"]) == ra["method"]:
            return A.owner(ra["method"])
        return m.get(cls, cls)

    changes, compared = [], []
    for (i, j), how in sorted(pairs.items()):
        rb, ra = B.ref_at[i], A.ref_at[j]
        kw_b, kw_a = rb["kind"] in KEYWORDS, ra["kind"] in KEYWORDS
        if kw_b or kw_a:
            if not (kw_b and kw_a):
                raise CaseError(f"{pairs_name}: line {B.toks[i]['line']} `{B.toks[i]['text']}` is paired with "
                                f"line {A.toks[j]['line']} `{A.toks[j]['text']}`: pair `this`/`super` only with each other")
            exp = expected_class(rb, ra, rb["kwclass"])
            compared.append((i, j, exp, ra["kwclass"], how))
            if ra["kwclass"] != exp:
                changes.append((i, j, "other object",
                                f"`{ra['name']}` now means an instance of {A.desc(ra['kwclass'])}, not of {A.desc(exp)}"))
            continue
        exp = expected_decl(m, rb["decl"])
        if not exp or exp == "ctor:":
            continue                      # it referred to a declaration that no longer exists
        compared.append((i, j, exp, ra["decl"], how))
        if ra["decl"] != exp:
            changes.append((i, j, kind_of_change(A, ra, exp), f"now refers to {A.desc(ra['decl'])}, not {A.desc(exp)}"))
        elif rb["receiver"] and ra["receiver"]:
            exp_r = expected_class(rb, ra, rb["receiver"])
            if ra["receiver"] != exp_r:
                changes.append((i, j, "other object", f"same {A.desc(ra['decl'])}, but on "
                                                      f"{A.desc(ra['receiver'])}.this, not {A.desc(exp_r)}.this"))
    # Overriding: a method with a counterpart should override the counterparts of what it overrode.
    overrides = []
    for d in B.decls.values():
        if d["kind"] != "METHOD" or d["static"] or d["id"] not in m:
            continue
        exp = [expected_decl(m, o) for o in d.get("overrides", [])]
        if not all(exp):
            continue                      # it overrode a method that no longer exists
        a = A.decls[m[d["id"]]]
        got = a.get("overrides", [])
        overrides.append((d["id"], a["id"], exp, got))
    paired_b = {i for i, _ in pairs}
    paired_a = {j for _, j in pairs}
    left_b = [i for i in sorted(B.ref_at) if i not in paired_b]
    left_a = [j for j in sorted(A.ref_at) if j not in paired_a]
    return {"B": B, "A": A, "compared": compared, "changes": changes, "left_b": left_b, "left_a": left_a,
            "overrides": overrides,
            "from_file": sum(1 for c in compared if c[4] == pairs_name), "pairs_name": pairs_name}


def kind_of_change(A, ra, exp):
    got = ra["decl"]
    de, dg = A.decls.get(exp), A.decls.get(got)
    if de is None and dg is None and exp.split("(")[0] == got.split("(")[0]:
        return "other overload"                       # library methods
    if de is None or dg is None:
        return "other declaration"
    if de["kind"] in EXEC_KINDS and dg["kind"] in EXEC_KINDS and de["name"] == dg["name"]:
        if de["owner"] == dg["owner"]:
            return "other overload"
        if de["sig"] == dg["sig"] and not dg["static"] and \
                de["owner"] in A.decls.get(dg["owner"], {}).get("supers", []):
            return "overriding method"
    if de["name"] == dg["name"] and A.scope_level(ra, got) < A.scope_level(ra, exp):
        return "captured"
    if de["name"] != dg["name"]:
        return "name not updated"
    return "other declaration"


def report(name, res, out, verbose=False):
    if "errors" in res:
        out.append(f"{name}: does not compile: {res['errors']}")
        return
    B, A, ch = res["B"], res["A"], res["changes"]
    n = len(res['compared'])
    ov = [o for o in res["overrides"] if set(o[2]) != set(o[3])]
    out.append(f"{name}: {len(ch)} of {n} names compared refer to something else "
               f"({res['from_file']} paired in {res['pairs_name']}, {n - res['from_file']} on unchanged lines), "
               f"{len(ov)} of {len(res['overrides'])} methods override something else; "
               f"not compared: {len(res['left_b'])} names before, {len(res['left_a'])} after")
    for i, j, tag, text in ch:
        out.append(f"  line {B.toks[i]['line']} -> {A.toks[j]['line']}  `{A.toks[j]['text']}`  [{tag}] {text}")
    line_of = lambda side, ident: next((side.toks[k]["line"] for k, d in side.decl_at.items() if d == ident), "?")
    for db, da, exp, got in ov:
        tag = "override lost" if not got else "override introduced" if not exp else "overrides something else"
        what = f"overrides {A.desc(got[0])}" if got else "overrides nothing"
        was = f"overrode {A.desc(exp[0])}" if exp else "overrode nothing"
        out.append(f"  line {line_of(B, db)} -> {line_of(A, da)}  `{A.decls[da]['name']}`  [{tag}] "
                   f"{A.desc(da)} {what}; before, {B.desc(db)} {was}")
    if verbose:
        for i, j, exp, got, how in res["compared"]:
            mark = "  " if exp == got else "!!"
            out.append(f"    {mark} {B.toks[i]['line']:>3} {B.toks[i]['text']:<14} -> {A.toks[j]['line']:>3} "
                       f"{A.toks[j]['text']:<14} {A.desc(got)}   ({how})")
        for side, label, left in ((B, "before", res["left_b"]), (A, "after", res["left_a"])):
            if left:
                out.append(f"    not compared ({label}): " +
                           ", ".join(f"{side.toks[k]['line']}:{side.toks[k]['text']}" for k in left))


def main():
    args = sys.argv[1:]
    verbose = "-v" in args
    javac_options = []
    if "--cp" in args:
        k = args.index("--cp")
        javac_options = ["-classpath", args[k + 1]]
        del args[k:k + 2]
    if "--list" in args:
        args.remove("--list")
        for folder in args:
            s = Side(folder, javac_options)
            for d in s.decls.values():
                print(f"{d['kind']:<16} {d['desc']}")
        return
    args = [a for a in args if a != "-v"] or ["examples"]
    folders = []
    for a in args:
        if not os.path.isdir(a):
            raise SystemExit(f"No such folder: {a}\n"
                             "Give a case folder (one with before/ and after/ inside) or a folder of such cases,\n"
                             "for example: python3 scripts/binding_diff.py examples/netbeans-235564-rename-field")
        if os.path.isdir(os.path.join(a, "before")):
            if not os.path.isdir(os.path.join(a, "after")):
                raise SystemExit(f"{a} has a before/ folder but no after/ folder.")
            folders.append(a)
        else:
            cases = sorted(os.path.join(a, d) for d in os.listdir(a)
                           if os.path.isdir(os.path.join(a, d, "before")) and os.path.isdir(os.path.join(a, d, "after")))
            if not cases:
                raise SystemExit(f"{a} has no before/ and after/ folders, and no subfolders that do.")
            folders += cases
    out = []
    for f in folders:
        name = os.path.basename(f.rstrip("/"))
        try:
            report(name, diff(f, "after", "pairs.txt", javac_options), out, verbose)
            if os.path.isdir(os.path.join(f, "correct")):
                report(name + " (correct version)", diff(f, "correct", "pairs-correct.txt", javac_options), out, verbose)
        except CaseError as e:
            out.append(f"{name}: error in the pairs file: {e}")
    print("\n".join(out))


if __name__ == "__main__":
    main()
