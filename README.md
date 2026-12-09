# Name binding in refactoring engine bugs

**A re-analysis of the 518 bugs in Wang et al., *Towards Understanding Refactoring Engine Bugs* (TOSEM 2026), asking one question: how many of them happen because the refactoring changed what a name refers to?**

**Data:** the bug list comes from the authors' replication package, [**HaiboWang1992/RETester**](https://github.com/HaiboWang1992/RETester) (commit [`11027d7`](https://github.com/HaiboWang1992/RETester/tree/11027d7fc7adc6e9c1fa151f0c1ff0f28b4a5368)), which is also where we read the report text and their labels.

> **This re-analysis was carried out by Claude Opus 5.5.** Claude read the bug reports, applied the classification criteria, wrote this repository, and ran the checks. See [How this re-analysis was made](#how-this-re-analysis-was-made) for what this means for the results.

## A refactoring with a binding error

Here is a Java class before and after IntelliJ IDEA renames method `foo1` to `foo2` ([IDEA-83831](https://youtrack.jetbrains.com/issue/IDEA-83831)):

```java
// Before
class RenameTest {
    static void foo1(Number n) { System.out.println("1"); }
    static void foo2(Long i)   { System.out.println("2"); }

    public static void main(String[] args) {
        long n = 0;
        foo1(n);              // prints 1
    }
}
```

```java
// After: Rename foo1 -> foo2
class RenameTest {
    static void foo2(Number n) { System.out.println("1"); }
    static void foo2(Long i)   { System.out.println("2"); }

    public static void main(String[] args) {
        long n = 0;
        RenameTest.foo2(n);   // prints 2
    }
}
```

Java allows two methods with the same name if their parameter types differ (overloading). After the rename, both `foo2` methods accept a `long`, and Java picks the more specific one, `foo2(Long)`. IntelliJ even qualified the call with the class name, `RenameTest.`, but that names the class, not the method, so it does not help.

The program still compiles, no warning appears, and a different method runs: the call `foo2(n)` now *binds* to a different declaration than `foo1(n)` did. That is a name-binding bug, and it is the subject of this re-analysis.

## The study we build on

Wang et al. ([paper](https://www.shinhwei.com/tosem25.pdf), [replication package](https://github.com/HaiboWang1992/RETester)) collected 518 bugs from the issue trackers of the refactoring engines in Eclipse JDT (240), IntelliJ IDEA (209) and NetBeans (69). They classified each bug by refactoring type, symptom, root cause and triggering conditions. Their main findings:

- **Refactorings** (Table 4). Extract, inline and move refactorings account for most bugs (149, 88 and 80 of 518).
- **Symptoms** (Table 5). Almost half the bugs leave code that does not compile (242 of 518), 106 crash the engine, and 66 change the program's behaviour.
- **Root causes** (Table 6, analysed for the 326 bugs that come with an input program and a fix). Incorrect transformations (109), incorrect flow analysis (97), incorrect precondition checking (62, mostly checks that are too weak), and incorrect type resolving (45).
- **Triggers** (Section 4.4). Only 15 of the 518 bugs need non-default settings. The inputs often use lambdas, generics, enums, or inner and anonymous classes.

## Our question

Wang et al. designed their categories for the people who build refactoring engines: the symptoms describe how a failure shows during a refactoring, and the root causes say which part of the engine went wrong. Their careful labelling of 518 bugs, and their public replication package, make it possible to look at the same bugs along another dimension, one that matters for research on name binding:

> In how many of these bugs did the refactoring change what a name refers to, or leave it referring to nothing? And how many of those produce code that still compiles but behaves differently?

This dimension runs across their root-cause categories rather than lining up with one of them. Of the 157 binding bugs, 103 have an entry in the dataset's root-cause column: 42 are labelled "AST rewrite issue", 22 "flow analysis issue", 20 as precondition checks that are too weak or too strong, 16 "incorrect type resolving", and 3 other causes.

## Key findings

| Finding | Bugs |
|---|---|
| Bug reports we could read | **488** of 518 |
| Bugs caused by name binding | **157 of 488 (32%)** |
| …of which the refactored program no longer compiles | 127 |
| …of which the refactored program **compiles but silently behaves differently** | **16** |
| …of which no broken program results: the engine crashes or refuses (4), the outcome is unclear (9), or the refactored program is correct but not what the refactoring should produce (1) | 14 |
| Bugs that leave a broken program (one that does not compile, or compiles but behaves differently) | 279 of 488 |
| …of which caused by binding (127 + 16) | **143 of 279 (51%)** |
| Binding bugs found in every engine | Eclipse JDT 57, IntelliJ IDEA 74, NetBeans 26 |

Binding cuts across refactorings: move (42), rename (23), inline method (16), extract method (15), extract variable (10), pull up (8) and more.

Every bug whose output compiles and whose report gives enough code was run, and a [binding diff](#running-the-bugs-and-comparing-bindings) compared what each name refers to before and after. It finds the changed name or override in all 16 silent binding bugs, and none in any of the 16 non-binding ones.

## What "binding went wrong" means

A refactoring gets binding right if every name in the output refers to the same declaration as in the input, or to its intended counterpart, and every reference it should update is updated. The 157 bugs get this wrong in seven ways:

| Kind | Bugs | Example |
|---|---|---|
| Missing or wrong qualification/import | 45 | Moving constant `FOO` from `Constants` to `FooConstants` turns `case Constants.FOO:` in another class's `switch` into `case FOO:`, with no qualifier or import, so `FOO` no longer resolves. |
| Reference no longer resolves | 44 | Extracting `list.get(i)` into a variable, replacing all occurrences, declares the variable before the loop that defines `i`, where `i` doesn't exist yet. |
| Name capture, shadowing or conflict | 32 | A method has a local variable `b` and creates an anonymous subclass of `A` that calls `println(b)`. Renaming `A`'s field `a` to `b` makes that call print the inherited field instead of the local variable. |
| Visibility/access | 15 | Moving a method to another class leaves it calling a `private` helper of its old class, which it can no longer access. |
| Override introduced or lost | 11 | Adding a parameter to `toString()` silently stops it overriding `Object.toString()`. |
| Overload resolution changed | 6 | `foo()` returns `'a'` as an `int`. Inlining it turns `goo(foo())` into `goo('a')`, which calls `goo(char)` instead of `goo(int)`. |
| Other (the engine resolved a name wrongly) | 4 | Renaming one local class `Dummy` also renames a different local class with the same name. |

Most of these fail loudly: when a reference no longer resolves, the compiler rejects the result. **Name capture is the silent kind.** It accounts for 11 of the 16 binding bugs whose output compiles but behaves differently, because the name still resolves, just to the wrong declaration. One bug, Eclipse 77438, is neither loud nor silent: a reference to a pulled-up field is left as `A.VALUE` instead of `Super.VALUE`. The program is correct, since `A` inherits the field, but it is not what Pull Up should produce.

## Running the bugs and comparing bindings

We looked at all 45 bugs whose output was labelled as compiling. Where the report gives enough code ([the rule](examples/README.md)), [`examples/`](examples/) holds the program before and after the refactoring: 33 bugs, 17 binding-related and 16 not. Run them with `examples/run_examples.sh` (JDK 11+).

Running a program shows *that* its behaviour changed, not *which* name caused it. The binding diff answers that: the Java compiler says what every name refers to before and after, and the diff lists each name that now refers to something else, and each method that now overrides something else. Which names correspond is written by hand, a few lines per example.

| Bugs whose output was labelled as compiling | Bugs | What the binding diff finds |
|---|---|---|
| Binding-related, behaves differently | 16 | The change the bug is about, in every one, and nothing else |
| Binding-related, correct but not as specified (Eclipse 77438) | 1 | No change: `A.VALUE` still reaches the moved field, though Pull Up should have written `Super.VALUE` |
| Not binding-related | 16 | No change in any |
| Output turned out not to compile | 4 | Not run; relabelled "does not compile" |
| Not enough code in the report | 8 | Not run |

The 16 silent binding bugs:

| Bug | Refactoring | What happens | Output before → after | Diff finds |
|---|---|---|---|---|
| [Eclipse 149775](https://bugs.eclipse.org/bugs/show_bug.cgi?id=149775) | Extract Superclass | `super.method()` becomes `this.method()`: the method calls itself. | `ExistingSuper.method` → `StackOverflowError` | overriding method |
| [Eclipse 24941](https://bugs.eclipse.org/bugs/show_bug.cgi?id=24941) | Inline Method | An implicit char→int conversion is lost and a different overload runs. | `int` → `char` | other overload |
| [Eclipse 38469](https://bugs.eclipse.org/bugs/show_bug.cgi?id=38469) | Inline Method | `super.hashCode()` moves into an anonymous class, where `super` means a different object. | `outer object` → `anonymous object` | other object |
| [Eclipse 100846](https://bugs.eclipse.org/bugs/show_bug.cgi?id=100846) | Change Method Signature | A parameter added to `toString()` ends the override; the output stays `[]` only because the method just calls `super`. | `[]` → `[]` | override lost |
| [IDEA-104417](https://youtrack.jetbrains.com/issue/IDEA-104417) | Rename Field | Field and parameter get the same name, so `isEnabled = isEnabled` assigns the parameter to itself. | `true` → `false` | captured |
| [IDEA-114908](https://youtrack.jetbrains.com/issue/IDEA-114908) | Move Members | `Foo.foo()` becomes `foo()` inside a class that has its own `foo()`: infinite recursion. | `Foo.foo` → `StackOverflowError` | captured |
| [IDEA-122014](https://youtrack.jetbrains.com/issue/IDEA-122014)\* | Extract Method | Code in an inner class is replaced as a duplicate, but its `setBackground` meant the inner class. | `B turned red` → `A turned red` | other object |
| [IDEA-124385](https://youtrack.jetbrains.com/issue/IDEA-124385) | Anonymous class to lambda | An inner variable is renamed, but a use still says `data`, which now means the outer one. | `1` → `0` | name not updated |
| [IDEA-125934](https://youtrack.jetbrains.com/issue/IDEA-125934) | Rename Field | The renamed inherited field captures a local variable of the same name. | `2` → `1` | captured |
| [IDEA-144265](https://youtrack.jetbrains.com/issue/IDEA-144265) | Convert to Instance Method | `foo.bar = bar` becomes `bar = bar`: the parameter shadows the field. | `x` → `null` | captured |
| [IDEA-151440](https://youtrack.jetbrains.com/issue/IDEA-151440) | Move Members | Moved members hide inherited ones, so existing uses now reach them. | `1 true` → `2 false` | captured (2 names) |
| [IDEA-83831](https://youtrack.jetbrains.com/issue/IDEA-83831) | Rename Method | The renamed method's call now resolves to an existing overload (the example at the top). | `1` → `2` | other overload |
| [IDEA-97777](https://youtrack.jetbrains.com/issue/IDEA-97777)\* | Extract Method | A call to `myTest(List)`, replaced as a duplicate, now reaches `myTest(Collection)`. | `List Collection` → `Collection Collection` | other overload |
| [NetBeans 235564](https://bz.apache.org/netbeans/show_bug.cgi?id=235564) | Rename Field | Renaming inner field `y` to `x` makes the `x` in `y = x + 1` mean the inner field. | `11` → `1` | captured |
| [NetBeans 7299](https://github.com/apache/netbeans/issues/7299) | Rename Field | `j = i` becomes `i = i`: the renamed field shadows the local variable. | `1` → `0` | captured |
| [NetBeans 7301](https://github.com/apache/netbeans/issues/7301) | Rename Method | A call to the outer `m()` becomes `k()`, which now means the inner class's own `k()`: infinite recursion. | `outer method` → `StackOverflowError` | captured |

\* The report only says what the refactoring offers to do; we wrote out the result.

All 16 outputs compile, so a compiler cannot catch these bugs; checking what each name refers to, and what each method overrides, catches every one. Thirteen examples also have a `correct/` version, the output a correct refactoring would give; it prints the same as before, and the diff finds no change. The full output is in [`examples/binding-diff.txt`](examples/binding-diff.txt); rerun it with `python3 scripts/binding_diff.py examples/` (JDK 17+). Details: [`METHOD.md`](METHOD.md), steps 9 and 11. To use the diff on your own code, see [`scripts/README.md`](scripts/README.md).

## What's in this repository

| Path | Contents |
|---|---|
| [`data/classification.csv`](data/classification.csv) | One row per bug (518): link, our labels, a one-sentence piece of evidence, how the outcome was checked (`checked`) and where the text was read (`text_source`). Wang et al.'s labels are read from their repository, not copied. |
| [`data/consistency_check.csv`](data/consistency_check.csv) | Labels from two passes over a random sample of 30 bugs. |
| [`METHOD.md`](METHOD.md) | Classification criteria, process, and limitations. |
| [`scripts/summarize.py`](scripts/summarize.py) | Recomputes every number in this README except the binding diff's, from the CSV and Wang et al.'s labels at the pinned commit. |
| [`examples/`](examples/) | Runnable before-and-after code for 33 bugs (17 binding-related, 16 not), correct versions for 13, and the binding diff's output (see above). |
| [`scripts/binding_diff.py`](scripts/binding_diff.py), [`scripts/BindingDump.java`](scripts/BindingDump.java) | The binding diff: lists the names that refer to a different declaration, and the methods that override something else, after a refactoring. How it works and how to use it: [`scripts/README.md`](scripts/README.md). |

## How this re-analysis was made

All 488 labels come from one AI model (Claude Opus 5.5), applying the same written criteria between 3 and 8 December 2026. What that means for the results:

- **Consistent with itself.** Relabelling 30 bugs gave the same binding label 30/30 and the same outcome 29/30. That shows consistency, not inter-rater reliability ([`METHOD.md`](METHOD.md), step 4).
- **Checked blind on two samples.** A human coder labelled 40 bugs in two rounds without seeing our labels. After re-reading, the two agree on 36 of 40. In the other 4, one side says "unclear", so no bug is binding-related for one side and not for the other (step 6).
- **Outcomes checked by running code.** Compiling and running the reports' code changed 11 labels of binding bugs (step 7) and 5 of other bugs (step 11).
- **Binding labels checked by a tool, where the code allows.** See the table above. The 127 binding bugs whose output does not compile are not covered; their labels rest on the reports (step 11).
- **Missed binding bugs looked for.** Seven reports labelled not binding-related quote a binding-type compiler message. All were re-read, and one was relabelled (step 10).
- **AI models can misread, and can state errors confidently.** Every label has a link and a one-sentence piece of evidence, so it can be checked against the report in a minute or two.
- **Reproducible numbers, judgement-based labels.** `scripts/summarize.py` recomputes every count from the CSV. Another coder may disagree on borderline cases; [`METHOD.md`](METHOD.md) lists the known ones.

## Limitations

Please read [`METHOD.md`](METHOD.md) before reusing the numbers. The main points:

- **30 reports could not be read**, 29 of them in the NetBeans Bugzilla archive, which now requires a login. Over all 518 bugs, the binding count lies between 157 and 213.
- **"Behaves differently" is a lower bound.** We used it only where the report shows that the output compiles, or where we ran the code. Nine binding bugs still have an unclear outcome, seven of them engine-side problems such as false warnings.
- **Our outcome is not Wang et al.'s symptom.** Our outcome describes the program that comes out; their symptom describes the whole refactoring, engine included. The two differ for 20 binding bugs; for example, output that compiles and then overflows the stack is "compiles, behaves differently" for us. `scripts/summarize.py` lists these 20 bugs with both labels.
- **Report text only.** Labels rest on the report text; the CSV's `text_source` says where each was read, eight of them through a web-fetch tool that returns a summary. Screenshots were read for eight NetBeans issues; attachments were not examined.

## Contributing

Corrections are welcome. Open an issue naming the bug ID, the label you would change, and why. Independent labels for any random sample of bugs are especially valuable, because they would let us report agreement between an AI coder and human coders. If you send labels, please do it without looking at ours first.

## Credit and citation

This re-analysis would not exist without Wang et al.'s work in collecting and carefully labelling these bugs, and in publishing their data. All bugs, and the selection of them, come from:

> H. Wang, Z. Xu, H. Zhang, N. Tsantalis, and S. H. Tan. *Towards Understanding Refactoring Engine Bugs.* ACM Transactions on Software Engineering and Methodology 35(5), 2026. Replication package: <https://github.com/HaiboWang1992/RETester>

This repository links to their dataset rather than copying it: the CSV holds bug IDs, links, titles and our own labels, and each row links to the original report. If you use the re-analysis, please cite both the original study and this repository (see [`CITATION.cff`](CITATION.cff)).

## About

[Casper Bach](https://casperbach.net) (FORM, University of Southern Denmark) works on the correctness of program transformations with respect to name binding.

## Licence

[CC0 1.0](LICENSE): this re-analysis (labels, documentation and scripts) is dedicated to the public domain, so you can reuse it without conditions. If you use it, please still cite it and the original study (see [`CITATION.cff`](CITATION.cff)).

The bug selection is Wang et al.'s, and their labels stay in [their repository](https://github.com/HaiboWang1992/RETester). The example programs reproduce short code snippets from the linked bug reports.
