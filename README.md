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

This dimension runs across their root-cause categories rather than lining up with one of them. Of the 147 binding bugs, 103 have an entry in the dataset's root-cause column: 43 are labelled "AST rewrite issue", 22 "flow analysis issue", 19 as precondition checks that are too weak or too strong, 16 "incorrect type resolving", and 3 other causes.

## Key findings

| | |
|---|---|
| Bug reports we could read | **474** of 518 |
| Bugs caused by name binding | **147 of 474 (31%)** |
| …of which the output no longer compiles | 109 |
| …of which the output **compiles and silently behaves differently** | **14** |
| Share of bugs that produce wrong code (does not compile, or behaves differently) caused by binding | **123 of 260 (47%)** |
| Binding bugs found in every engine | Eclipse JDT 58, IntelliJ IDEA 73, NetBeans 16 |

Binding cuts across refactorings: move (39), rename (19), inline method (16), extract method (14), extract variable (10), pull up (9) and more.

## What "binding went wrong" means

A refactoring preserves binding if every name in the output refers to the same declaration as in the input, or to its intended renamed counterpart. The 147 bugs break this in seven ways:

| Kind | Bugs | Example |
|---|---|---|
| Missing or wrong qualification/import | 41 | Moving constant `FOO` from `Constants` to `FooConstants` turns `case Constants.FOO:` in another class's `switch` into `case FOO:`, with no qualifier or import, so `FOO` no longer resolves. |
| Reference no longer resolves | 39 | Extracting `list.get(i)` into a variable, replacing all occurrences, declares the variable before the loop that defines `i`, where `i` doesn't exist yet. |
| Name capture, shadowing or conflict | 32 | A method has a local variable `b` and creates an anonymous subclass of `A` that calls `println(b)`. Renaming `A`'s field `a` to `b` makes that call print the inherited field instead of the local variable. |
| Visibility/access | 14 | Moving a method to another class leaves it calling a `private` helper of its old class, which it can no longer access. |
| Override introduced or lost | 10 | Adding a parameter to `toString()` silently stops it overriding `Object.toString()`. |
| Overload resolution changed | 7 | `foo()` returns `'a'` as an `int`. Inlining it turns `goo(foo())` into `goo('a')`, which calls `goo(char)` instead of `goo(int)`. |
| Other (the engine resolved a name wrongly) | 4 | Renaming one local class `Dummy` also renames a different local class with the same name. |

Most of these fail loudly: when a reference no longer resolves, the compiler rejects the result. **Name capture is the silent kind.** It accounts for 10 of the 14 binding bugs whose output compiles but behaves differently, because the name still resolves, just to the wrong declaration.

## Five bugs you can run

[`examples/`](examples/) holds the before and after code from five bug reports. Each has, at most, a `main()` and a print statement added so the difference is visible. Run `examples/run_examples.sh` (JDK 11+):

```
eclipse-149775-extract-superclass   before: ExistingSuper.method  after: StackOverflowError
eclipse-24941-inline-method         before: int                   after: char
idea-114908-move-members            before: Foo.foo               after: StackOverflowError
idea-125934-rename-field            before: 2                     after: 1
idea-83831-rename-method            before: 1                     after: 2
```

| Bug | Refactoring | What happens |
|---|---|---|
| [Eclipse 149775](https://bugs.eclipse.org/bugs/show_bug.cgi?id=149775) | Extract Superclass | `super.method()` becomes `this.method()`: the method calls itself. |
| [Eclipse 24941](https://bugs.eclipse.org/bugs/show_bug.cgi?id=24941) | Inline Method | An implicit char→int conversion is lost and a different overload runs. |
| [IDEA-114908](https://youtrack.jetbrains.com/issue/IDEA-114908) | Move Members | `Foo.foo()` becomes `foo()` inside a class that has its own `foo()`: infinite recursion. |
| [IDEA-125934](https://youtrack.jetbrains.com/issue/IDEA-125934) | Rename Field | The renamed inherited field captures a local variable of the same name. |
| [IDEA-83831](https://youtrack.jetbrains.com/issue/IDEA-83831) | Rename Method | The renamed method's call now resolves to an existing overload. |

## What's in this repository

| Path | Contents |
|---|---|
| [`data/classification.csv`](data/classification.csv) | One row per bug (518): link, our labels (binding-related, subcategory, outcome, refactoring type), and a one-sentence piece of evidence from the report. Wang et al.'s own labels are not copied here; the script reads them from their repository. |
| [`data/consistency_check.csv`](data/consistency_check.csv) | Labels from two passes over a random sample of 30 bugs. |
| [`METHOD.md`](METHOD.md) | Classification criteria, process, and limitations. |
| [`scripts/summarize.py`](scripts/summarize.py) | Recomputes every number in this README: from the CSV, plus Wang et al.'s labels (fetched from their repository at the pinned commit) for the two comparisons with their categories. |
| [`examples/`](examples/) | The five runnable examples above. |

## How this re-analysis was made

All 474 labels come from a single AI model (Claude Opus 5.5) in one session. What that means for the results:

- **Consistent with itself.** The consistency check re-labelled 30 bugs with the same model in the same session, with its first labels still in its working context. Agreement was 30/30 for binding-related and 29/30 for outcome, but this shows the criteria were applied consistently. It is not inter-rater reliability.
- **Checked blind on a sample.** A stratified random sample of 20 bugs was also classified by hand, without seeing the labels, and the differences were reconciled by re-reading the reports. Wherever both sides gave a definite verdict on whether a bug is binding-related, they agree: no bug is binding-related for one and not for the other. The only two differences are bugs one side marked "unclear". See [`METHOD.md`](METHOD.md) for details.
- **AI models can misread code or reports, and can state errors confidently.** Every label therefore has a link and a one-sentence piece of evidence, so it can be checked against the original report in a minute or two.
- **The numbers are reproducible, the judgements are not mechanical.** `scripts/summarize.py` recomputes every count from the CSV. Another coder applying the same criteria may disagree on borderline cases; [`METHOD.md`](METHOD.md) lists the known ones.

## Limitations

Please read [`METHOD.md`](METHOD.md) before reusing the numbers. Besides the points above:

- **44 reports could not be read.** 43 NetBeans Bugzilla reports are behind a login wall, and one Eclipse report (bug 50139) is listed without a link or text in the original dataset, while the Eclipse tracker was offline when we tried it. Each is marked `unreachable` in the CSV with its reason. Over all 518 bugs, the binding count lies between 147 and 216.
- **"Behaves differently" is a lower bound.** We used that label only where the report says or shows that the output compiles. Twenty binding-related bugs have an unclear outcome.
- **Our outcome labels and Wang et al.'s symptom labels answer different questions.** Their symptoms describe what happened during the refactoring, for example that the engine crashed or that the output did not compile. Our outcome describes only the program that comes out, as far as the report shows it. The two mostly agree, but for 19 of the 147 binding bugs they differ on whether the output compiles but behaves differently; for example, we label output that compiles and then overflows the stack at run time as "compiles, behaves differently". `scripts/summarize.py` lists these 19 bugs with both labels, reading Wang et al.'s from their repository.
- **The text read was the original authors' snapshot.** For Eclipse and IntelliJ we read the report text in the original replication package, not the live trackers. The labels rest on the report text, without screenshots or attachments.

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
