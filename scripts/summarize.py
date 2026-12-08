"""Recomputes every number quoted in README.md.

The main numbers use only data/classification.csv. Two comparisons with Wang et al.'s own
labels (their root causes and symptoms) read those labels from their replication package,
at the commit this re-analysis used. By default the files are downloaded from GitHub;
pass --wang PATH to use a local clone of https://github.com/HaiboWang1992/RETester instead.

Usage: python3 scripts/summarize.py [--wang PATH]   (needs pandas)
"""
import argparse
import re
from pathlib import Path

import pandas as pd

WANG_REPO = "https://github.com/HaiboWang1992/RETester"
WANG_COMMIT = "11027d7fc7adc6e9c1fa151f0c1ff0f28b4a5368"
WANG_RAW = f"https://raw.githubusercontent.com/HaiboWang1992/RETester/{WANG_COMMIT}"

# file in their dataset/ folder -> (our bug_id prefix, their symptom column)
WANG_FILES = {
    "Eclipse_bug_reports_from_bugzilla.csv": ("Eclipse-bz#", "symptom category"),
    "Eclipse_bug_reports_from_github.csv": ("JDT-gh#", "symptom category"),
    "IDEA_bug_reports.csv": ("", "symptoms"),
    "Netbeans_bug_reports_from_bugzilla.csv": ("NB-bz#", "symptom category"),
    "Netbeans_bug_reports_from_github.csv": ("NB-gh#", "symptom category"),
}
WRONG = ["does not compile", "compiles, behaves differently"]


def wang_bug_id(row, prefix):
    if prefix == "":
        return re.search(r"IDEA-\d+", row["url"]).group(0)
    if "id_number" in row and str(row["id_number"]).strip():
        return prefix + str(row["id_number"]).strip()
    return prefix + re.search(r"issues/(\d+)", row["html_url"]).group(1)


def load_wang(local):
    frames = []
    for name, (prefix, symptom_col) in WANG_FILES.items():
        src = Path(local) / "dataset" / name if local else f"{WANG_RAW}/dataset/{name}"
        d = pd.read_csv(src, dtype=str, keep_default_na=False)
        frames.append(pd.DataFrame({
            "bug_id": [wang_bug_id(r, prefix) for _, r in d.iterrows()],
            "wang_symptom": d[symptom_col],
            "wang_root_cause": d["root cause"] if "root cause" in d else "",
        }))
    return pd.concat(frames, ignore_index=True)


def pct(a, b):
    return f"{a} of {b} ({100 * a / b:.0f}%)"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--wang", help="path to a local clone of RETester")
    args = parser.parse_args()

    root = Path(__file__).resolve().parent.parent
    df = pd.read_csv(root / "data" / "classification.csv", keep_default_na=False)
    readable = df[df.binding_related != "unreachable"]
    yes = readable[readable.binding_related == "yes"]

    print("Bugs in Wang et al.:", len(df))
    print("Readable reports:", len(readable), "| unreachable:", (df.binding_related == "unreachable").sum())
    print()
    print("Binding-related:", pct(len(yes), len(readable)))
    print("Unclear:", (readable.binding_related == "unclear").sum(), "| not binding-related:",
          (readable.binding_related == "no").sum())
    print("Range over all 518 (lower = yes only, upper = yes + unclear + unreachable):",
          len(yes), "to", len(yes) + (readable.binding_related == "unclear").sum()
          + (df.binding_related == "unreachable").sum())
    print()
    print("Outcome of the binding-related bugs:")
    print(yes.outcome.value_counts().to_string())
    print()
    print("Subcategories:")
    print(yes.subcategory.value_counts().to_string())
    print()
    print("Per engine (readable reports):")
    print(pd.crosstab(readable.engine, readable.binding_related).to_string())
    print()
    print("Refactoring types of the binding-related bugs:")
    print(yes.refactoring_type.value_counts().head(6).to_string())
    print()
    wrong = readable[readable.outcome.isin(WRONG)]
    print("Among bugs whose output is broken (does not compile, or compiles but behaves differently):")
    print(pd.crosstab(wrong.binding_related, wrong.outcome, margins=True).to_string())
    print()
    silent = wrong[wrong.outcome == "compiles, behaves differently"]
    print("Silent behaviour changes caused by binding:",
          pct((silent.binding_related == "yes").sum(), len(silent)))
    print(silent[silent.binding_related == "yes"].subcategory.value_counts().to_string())

    print()
    print("How the outcomes of the binding-related bugs were confirmed (column 'checked'):")
    kind = yes.checked.str.replace(r" \(.*\)$", "", regex=True).replace("", "from the report text")
    print(kind.value_counts().to_string())

    cc = pd.read_csv(root / "data" / "consistency_check.csv", keep_default_na=False)
    print()
    for col in ["binding", "subcategory", "outcome"]:
        print(f"Consistency check, {col}:", (cc[f"pass1_{col}"] == cc[f"pass2_{col}"]).sum(), "of", len(cc))

    # Comparisons with Wang et al.'s own labels, read from their replication package.
    print()
    source = args.wang or f"{WANG_REPO} at commit {WANG_COMMIT[:7]}"
    print("Wang et al.'s labels read from:", source)
    wang = load_wang(args.wang)
    joined = yes.merge(wang, on="bug_id", how="left", validate="one_to_one")
    assert joined.wang_symptom.notna().all(), "some bugs not found in Wang et al.'s files"

    def rc_group(label):
        label = label.strip().lower()
        if not label:
            return None
        if "precondition" in label or "precondtion" in label:
            return "precondition checking"
        return {"ast rewrite issue": "AST rewriting", "flow analysis issue": "flow analysis",
                "incorrect type resolving": "type resolving"}.get(label, "other")

    groups = joined.wang_root_cause.map(rc_group).dropna()
    print()
    print("Binding bugs with a root-cause label in Wang et al.'s dataset:", len(groups))
    print(groups.value_counts().to_string())

    sym = joined.wang_symptom.str.strip().str.lower()
    ours_bc = joined.outcome == "compiles, behaves differently"
    diff = joined[(sym == "behavior change") != ours_bc]
    print()
    print("Binding bugs where our outcome and Wang et al.'s symptom differ on behaviour change:", len(diff))
    print(diff[["bug_id", "wang_symptom", "outcome"]].to_string(index=False))


if __name__ == "__main__":
    main()
