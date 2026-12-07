# Method

## Data

The unit of analysis is one bug from the list of 518 refactoring-engine bugs in Wang et al. (TOSEM 2026): Eclipse JDT 240, IntelliJ IDEA 209, NetBeans 69. The list comes from the `dataset/` folder of their replication package, [HaiboWang1992/RETester](https://github.com/HaiboWang1992/RETester), at commit [`11027d7`](https://github.com/HaiboWang1992/RETester/tree/11027d7fc7adc6e9c1fa151f0c1ff0f28b4a5368) (3 May 2025); the counts match Table 2 of the paper.

Text read for each bug:

| Engine | Bugs | Text read | Readable |
|---|---|---|---|
| Eclipse JDT | 240 | Report text in the replication package (`auto_labeling/source/source_with_content/`) | 239 (bug 50139 is listed without a URL or text in the original dataset, and bugs.eclipse.org was offline on 2026-12-03) |
| IntelliJ IDEA | 209 | Report text in the replication package | 209 |
| NetBeans (GitHub) | 26 | Live GitHub issues, 2026-12-03 | 26 |
| NetBeans (Bugzilla) | 43 | bz.apache.org/netbeans requires a login for anonymous visitors (checked 2026-12-03) | 0 |

Rows that could not be read are marked `unreachable` and excluded from all percentages. The labels rest on the report text, without screenshots or attachments.

## Process

1. The criteria below were written down before any bug was labelled.
2. Every readable report was read and labelled once, in file order. Where the beginning of a report did not settle the label, the full report was read before labelling (38 reports).
3. All labels, criteria and evidence sentences were produced by Claude Opus 5.5 in a single session, following a definition, label set and rules specified in advance by the repository's author.
4. Consistency check: 30 readable bugs were drawn at random (Python `random.seed(20261203)`) and labelled again by the same model, in the same session, from their full text. Agreement: binding-related 30/30, subcategory 30/30, outcome 29/30 (Eclipse JDT issue #39, an extract-variable bug whose output throws an NPE at run time, was first labelled "crash/refuses", then "compiles, behaves differently"; the CSV uses the second label). The second pass was made with the first labels in view, so this checks that the criteria were applied consistently. Step 6 compares the labels with a human coder.
5. The five examples in `examples/` were compiled and run with JDK 21 to confirm that both versions compile and that their output differs.
6. Human spot checks. Round 1: a human coder independently classified a stratified random sample of 20 readable bugs (seed 20261207) without seeing the labels: 4 labelled binding-related with output that compiles but behaves differently, 5 other binding-related, 9 not binding-related and 2 unclear. They then re-read the reports where the two differed (for Eclipse 149775, after discussion). On whether a bug is binding-related, a first, quick pass agreed on 16 of 20 bugs; after re-reading, 18 of 20. After re-reading, no bug is judged binding-related by one side and not by the other; in both remaining differences, one side said "unclear". The check covers the binding-related label only; outcomes were not re-checked.

   Many reports are hard for an outsider to assess for binding. They are written for the engine's developers, often show code only inline or in a screenshot, and rarely say which declaration a name ended up referring to. Doubtful cases are labelled "unclear" rather than "yes" (see the criteria below), which makes the binding-related count conservative. A sample of 20 shows that the classification is broadly sound, not that the counts are exact: they are careful estimates, not precise measurements.

## Classification criteria

### binding_related
**yes**: the report shows or states that the refactoring did one of these:
1. made a name in the output refer to a different declaration than before or than intended (capture, shadowing, hiding,
   changed overload choice, override introduced or lost, `this`/`super`/outer-instance now meaning something else);
2. left a reference that no longer resolves (undefined symbol, stale reference to a moved, renamed or inlined element, a
   pattern or local variable now out of scope, a type or member referenced from a place where it cannot be named);
3. made a name ambiguous or doubly declared in one scope ("already defined", duplicate class, conflicting method);
4. should have changed a reference's spelling, qualification or import and did not (missing/wrong qualifier, missing,
   wrong or leftover import, a fully qualified name not updated, a static import not updated);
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
- `crash/refuses`: exception, error dialog, or the refactoring is rejected/unavailable.
- `unclear`: anything else (wrong preview, unnecessary change, comment loss, unspecified).

### refactoring type
Normalised from the report (rename, move, extract method, extract variable, inline method, inline variable, pull up, push
down, change signature, introduce parameter, encapsulate field, extract interface/superclass, convert/other).

## Known limitations

- **Single AI coder.** All labels come from one AI model in one session (step 3). AI models can misread reports or code, so every row links to its report and gives a one-line justification.
- **Snapshot text.** Eclipse and IntelliJ reports were read from the text the original authors downloaded, not from the live trackers. Comments added later are not reflected.
- **Reporter claims vs. code.** Several NetBeans reports (issues 7295, 7300, 7302, 7303, 7304) describe an outcome that the code shown does not support, or show only a screenshot of the result. Their outcome is labelled `unclear`.
- **Engine-side problems are included.** The 147 binding-related bugs include a few where the engine, not the output, got binding wrong: spurious shadowing or accessibility warnings, renaming the wrong elements, refusing a valid rename. In 123 of the 147, the output code itself was wrong (109 do not compile, 14 behave differently).
- **Strict definition.** About ten bugs labelled `no` are binding-adjacent: arguments rewritten wrongly when the receiver becomes `this` (e.g. Eclipse 41468, IDEA-78519), access rules for overriding methods (Eclipse 444354, IDEA-88471), a missing type argument on a moved type (Eclipse 95145), unnecessary requalification of a reference that still binds correctly (IDEA-104308). A broader definition would add these.
- **Crashes.** 78 of the `no` bugs are crashes whose report gives only a stack trace. Some may fail inside name resolution; crashes were labelled binding-related only when the report said so, and the few whose traces point at reference-finding code are labelled `unclear`.
- **Unreadable reports.** The titles of the 43 unreadable NetBeans reports suggest that roughly ten of them could be binding-related (e.g. 235564 "Rename refactor can break code when new name shadows existing name", 236189 "Illegal qualified enum names after Move refactoring"). They were not labelled from titles, but the binding count is therefore more likely an undercount than an overcount.
- **Root-cause column.** The dataset's root-cause column covers 339 bugs (Eclipse 135, IntelliJ 204), while the paper's root-cause analysis (Table 6) covers 326 (Eclipse 122, IntelliJ 204). The column's labels (e.g. "AST rewrite issue") also differ from the category names in the paper (e.g. "Incorrect Transformations"). We use the column as published.
- **Outcome vs. symptom.** Our `outcome` describes the program produced by the refactoring; Wang et al.'s symptom describes the refactoring as a whole, including the engine (Section 4.2 of their paper). For 19 binding bugs the two differ on whether the output compiles but behaves differently; `scripts/summarize.py` lists them.
- **Clustering.** The 26 NetBeans GitHub issues were filed by one reporter within a few days in April 2024.
