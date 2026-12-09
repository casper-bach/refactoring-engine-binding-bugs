# Method

## Data

The 518 bugs are the list in Wang et al. (TOSEM 2026): Eclipse JDT 240, IntelliJ IDEA 209, NetBeans 69. It comes from the `dataset/` folder of their replication package, [HaiboWang1992/RETester](https://github.com/HaiboWang1992/RETester), at commit [`11027d7`](https://github.com/HaiboWang1992/RETester/tree/11027d7fc7adc6e9c1fa151f0c1ff0f28b4a5368) (3 May 2025); the counts match Table 2 of the paper.

| Engine | Bugs | Text read | Readable |
|---|---|---|---|
| Eclipse JDT | 240 | Report text in the replication package (`auto_labeling/source/source_with_content/`) | 239 (bug 50139 has no URL or text in the dataset, and bugs.eclipse.org was offline on 3 December 2026) |
| IntelliJ IDEA | 209 | Report text in the replication package | 209 |
| NetBeans (GitHub) | 26 | Live issues, 3 December 2026 | 26 |
| NetBeans (Bugzilla) | 43 | The archive requires a login: 6 read from a page saved while logged in, 8 from search-engine copies, 29 did not load (step 8) | 14 |

Unreadable rows are marked `unreachable` and left out of all percentages. Labels rest on the report text. Screenshots were read for eight NetBeans issues (steps 7 and 11); attachments were not examined.

## Process

1. **Criteria first.** The criteria below were written down before any bug was labelled.
2. **One pass.** Every readable report was labelled once, in file order. For 38, the full report had to be read.
3. **One AI coder.** Claude Opus 5.5 produced all labels, criteria and evidence sentences in one long conversation (3–8 December 2026), following a definition, label set and rules set in advance by the repository's author. Its working context was summarised along the way, so later labels rest on the written criteria, not on memory.
4. **Consistency check.** The same model relabelled 30 random bugs (`random.seed(20261203)`) from their full text, with the first labels in view. Agreement: binding-related 30/30, subcategory 30/30, outcome 29/30 (Eclipse JDT issue #39 went from "crash/refuses" to "compiles, behaves differently"). This shows the criteria were applied consistently; it is not inter-rater reliability.
5. **First examples.** 15 binding bugs got before/after code, compiled and run with JDK 21 to confirm that the output changes. Step 11 added 18 more.
6. **Human spot checks.** A human coder labelled random samples without seeing our labels, then re-read the reports where the two differed. Only the binding-related label was compared; outcomes were not checked.
   - **Round 1** (seed 20261207): 20 bugs, stratified (4 silent binding, 5 other binding, 9 not, 2 unclear). Agreement: 16 of 20 at first, 18 of 20 after re-reading.
   - **Round 2** (9 December 2026, seed 20261208): 20 more bugs (9 binding, 9 not, 2 unclear), leaving out Round 1's bugs and every bug named in the docs or discussed with the coder, which leaves out all 16 silent binding bugs. Agreement: 12 of 20 at first, 18 of 20 after re-reading. Most first differences came from how the criteria were applied and were resolved by re-reading the criteria and the reports; bugs.eclipse.org was down, so Eclipse reports were re-read from the replication package's copies. The re-reading changed one of our labels: IDEA-91371 from no to unclear.

   In all four remaining differences, one side said "unclear": no bug is "yes" for one side and "no" for the other. In two of them (Eclipse 136911, a crash, and Eclipse 97507, a lost type-parameter bound), the coder sees a possible binding cause where the criteria say no. Many reports are hard for an outsider to judge, and doubtful cases go to "unclear", so the counts are careful estimates, not exact measurements.
7. **Outcome checks.** For the 34 binding bugs whose outcome was "compiles, behaves differently" or "unclear", the report's code was compiled and run where possible, or the screenshot of NetBeans's output was read (issues 7295, 7299, 7300, 7301). Labels changed for 11 bugs:
   - 8 from "unclear" to "does not compile": IDEA-126312, 127411, 152098, 87543, and NetBeans 7295, 7300, 7302, 7303. In 7295 and 7300 the screenshots show an invalid qualifier, so their subcategory became "missing or wrong qualification/import".
   - IDEA-97777 to "compiles, behaves differently": a call reaches a different overload.
   - Eclipse 77438 to "compiles, behaves the same": the stale qualifier still reaches the same field, so the output is correct, but not what Pull Up should produce.
   - Eclipse 393932 to not binding-related: its "bogus" import names the class that was already meant; it is an unnecessary edit, not a reference left un-updated.

   Nine outcomes stay unclear, seven of them engine-side problems. The `checked` column says how each outcome was confirmed; earlier labels are in the repository's history.
8. **NetBeans Bugzilla.** The archive admits only logged-in users and turns away automated readers. 6 reports were read from a page the repository's author saved while logged in. 8 were read from search-engine copies, through a web-fetch tool that returns a summary rather than the full text (it was asked to quote code where code mattered). The other 29 stay `unreachable`. Of the 14, 10 are binding-related (9 do not compile; NetBeans 235564 behaves differently and has an example). The `text_source` column gives each row's source.
9. **Binding diff.** `scripts/binding_diff.py` asks javac, through its public API, what every name refers to before and after the refactoring, and compares names that correspond. Which names correspond is written by hand, a few lines per example (`pairs.txt`, written by the model; `-v` lists every pair). Unchanged declarations and identical lines are paired automatically. A name counts as changed if it now refers to something other than the counterpart of its old declaration, or to the same member on a different object. An earlier version guessed the pairs with heuristics and was dropped as too complex. On the 15 examples, the diff finds exactly the 16 names the bugs are about, and its kinds match the subcategory labels (its 3 overloads are the 3 "overload resolution changed" bugs). In the 13 `correct/` versions, which the model wrote by fixing only the binding error in `after/`, it finds no change. How it works: `scripts/README.md`.
10. **Targeted re-read.** 7 reports labelled not binding-related quote a binding-type compiler message ("cannot be resolved", "has private access" and similar). All 7 were re-read, and one changed: in IDEA-88471, a method moved into an interface stays `private`, so its caller fails with "has private access" (criterion 5; now visibility/access, does not compile). Eclipse 444354 stays `no`: its error is an override rule, not a name that cannot be reached. In the other 5, the message appears only in discussion, in errors in the input, in a correct warning, or about a separate bug (Eclipse 572100, noted in its evidence).
11. **All compiling outputs.** To check both sides the same way, all 45 bugs whose output was labelled as compiling (17 binding-related, 28 not or unclear) went through one rule, agreed before the new cases were built: the report shows the input code, and shows the output (in text or a screenshot) or describes it exactly enough that writing it out is mechanical. Only what is needed to run the code may be added: a class around a fragment, a `main()`, print statements, and (added while applying the rule) minimal stand-ins for missing library types. `examples/README.md` lists every other change; none affects what a name refers to. The `checked` column records the decision for each bug.
    - 33 got examples: all 17 binding-related bugs and 16 others. Two binding examples from step 7 (IDEA-122014, IDEA-97777) go beyond the rule: their output is reconstructed from what the refactoring offers to do.
    - 4 do not compile as shown, and became "does not compile": IDEA-102024, 133700, 86007 and NetBeans 7293. None is binding-related; the closest, IDEA-102024's illegal forward reference, is an initialization-order rule, and the name still resolves to the same field (JLS §8.3.3).
    - NetBeans 7290 became "compiles, behaves the same", going by its screenshot.
    - 8 have too little code: code only in attachments, output neither shown nor exactly described, or fragments that depend on code the report does not give.

    The diff gained one check, needed for Eclipse 100846: a method should override the counterparts of what it overrode before. On all 33 examples, it finds exactly the changes each bug is about in the 16 binding bugs that behave differently (16 names, 1 lost override); none in Eclipse 77438, whose stale qualifier still reaches the moved field; and none among the 289 names compared in the 16 non-binding bugs. There, 38 names have no counterpart (removed code, or uses of what the refactoring introduced) and are not compared; the model read javac's resolution of the 26 in new code, and each refers to what it should.

## Classification criteria

### binding_related
**yes**: the report shows or states that the refactoring did one of these:
1. made a name in the output refer to a different declaration than before or than intended (capture, shadowing, hiding,
   changed overload choice, override introduced or lost, `this`/`super`/outer-instance now meaning something else);
2. left a reference that no longer resolves (undefined symbol, stale reference to a moved, renamed or inlined element, a
   pattern or local variable now out of scope, a type or member referenced from a place where it cannot be named);
3. made a name ambiguous or doubly declared in one scope ("already defined", duplicate class, conflicting method);
4. should have changed a reference's spelling, qualification or import and did not (missing/wrong qualifier, missing,
   wrong or leftover import, a fully qualified name not updated, a static import not updated), even where the old spelling
   still reaches the same declaration: the output is then correct, but not what the refactoring should produce (Eclipse
   77438). Adding a needless qualifier or import is an unnecessary edit, not this;
5. made a referenced member inaccessible from where it is now used (private/protected/package access across classes or
   packages), which is a failure of the name to resolve to an accessible declaration;
6. the engine itself resolved a name to the wrong declaration, so it changed the wrong references or missed some
   (e.g. rename also renames an unrelated overload; find-references misses usages), or refused a refactoring because of a
   spurious name conflict, or crashed in name/binding resolution, **when the report says so**.

**no**: the report shows a defect of another kind: evaluation order, side effects or data flow; control flow, exceptions,
`synchronized`, final-field assignment; modifiers that do not affect what a name resolves to; types or generics with no
change in what a name refers to; syntax produced by the printer (missing parentheses, braces, semicolons); comments,
formatting, Javadoc text; UI, preview, undo, performance; crashes whose report gives no binding cause; unnecessary edits.

**unclear**: the report's text does not say what went wrong (e.g. the result is only a screenshot and the code does not
make the failure evident), or it is too terse to choose between binding and another cause.

Doubts are resolved toward **unclear**, not yes.

### subcategory (yes only)
- `capture/shadowing/conflict`: a name now binds to a different, closer/inherited declaration, or collides with one
  (items 1 capture/hiding cases, 3).
- `unresolved reference`: item 2.
- `qualification/import`: item 4.
- `visibility/access`: item 5.
- `overload resolution changed`: a call now picks a different overload, or the engine confused overloads.
- `override introduced/lost`: a method now overrides, hides or stops overriding another, or `@Override` targets are broken.
- `other`: binding-related but none of the above (e.g. engine-side resolution crash).
If two apply, the one closest to the cause stated in the report wins.

### outcome
- `does not compile`: the report says or shows compile/syntax errors in the output.
- `compiles, behaves differently`: the report says or shows the output compiles but its behaviour (output, which method
  runs, which variable is written) differs. If the report says "behaviour change" but the code shown could not compile,
  use `unclear` and note it.
- `compiles, behaves the same`: the output compiles and the bug has no effect on behaviour (e.g. a stale qualifier that
  still reaches the same declaration).
- `crash/refuses`: exception, error dialog, or the refactoring is rejected/unavailable.
- `unclear`: anything else (wrong preview, unnecessary change, comment loss, unspecified).

### refactoring type
Normalised from the report (rename, move, extract method, extract variable, inline method, inline variable, pull up, push
down, change signature, introduce parameter, encapsulate field, extract interface/superclass, convert/other).

## Known limitations

- **Single AI coder.** All labels come from one AI model in one conversation (step 3). It can misread reports or code, so every row links to its report and gives a one-line justification.
- **Snapshot text.** Eclipse and IntelliJ text comes from the replication package, so comments added later are missing. Eight NetBeans Bugzilla reports were read as summaries (step 8).
- **Reporter claims vs. code.** Several NetBeans reports (7290, 7293, 7295, 7300, 7302, 7303, 7304) claim an outcome their code does not support, or show it only in a screenshot. Compiling the code or reading the screenshot settled six (steps 7 and 11); in 7304 the input itself does not compile, so it stays `unclear`.
- **Engine-side problems are included.** A few binding bugs are wrong engine behaviour rather than wrong output: spurious warnings, renaming the wrong elements, refusing a valid rename. In 143 of the 157, the output itself is wrong (127 do not compile, 16 behave differently).
- **Strict definition.** About ten `no` bugs are binding-adjacent: arguments rewritten wrongly when the receiver becomes `this` (Eclipse 41468, IDEA-78519), access rules for overriding methods (Eclipse 444354), a missing type argument on a moved type (Eclipse 95145), needless requalification of a reference that still binds correctly (IDEA-104308). A broader definition would add them.
- **Crashes.** 78 `no` bugs are crashes whose report gives only a stack trace. Crashes count as binding-related only when the report says so; the few whose traces point at reference-finding code are `unclear`.
- **Unreadable reports.** By their titles, about five of the 29 unreadable NetBeans reports could be binding-related (e.g. 98166 "[Push Down Field] Refactoring does not replace field reference"). They were not labelled from titles, so the binding count is more likely too low than too high.
- **Root-cause column.** The dataset's root-cause column covers 339 bugs, the paper's Table 6 covers 326, and the column's labels (e.g. "AST rewrite issue") differ from the paper's category names (e.g. "Incorrect Transformations"). We use the column as published.
- **Outcome vs. symptom.** Our outcome describes the program the refactoring produces; Wang et al.'s symptom describes the refactoring as a whole, engine included (their Section 4.2). The two differ for 20 binding bugs; `scripts/summarize.py` lists them.
- **Clustering.** The 26 NetBeans GitHub issues were filed by one reporter within a few days in April 2024.
