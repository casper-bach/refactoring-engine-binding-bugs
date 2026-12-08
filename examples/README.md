# Runnable examples

Each folder holds the code from one bug report: `before/` is the input program, `after/` is the engine's output. Run all of them with `./run_examples.sh` (JDK 11 or later), and the binding diff with `python3 scripts/binding_diff.py examples/` from the repository's root.

## Which bugs are here

All bugs whose output was labelled as compiling (45) were considered, binding-related or not. A bug gets an example if its report shows the input code, and either shows the output (in text or in a screenshot) or describes it exactly enough that writing it out is mechanical: a rename, a move, an inlined body. We add only what is needed to run the code: a class around a fragment, a `main()`, print statements, minimal stand-ins for missing library types (such as a logger that prints). Where we changed anything else, such as a constant so that a difference prints, the tables below say so. None of these additions changes which declaration a name refers to.

That gives 33 examples: 17 binding-related and 16 not. Of the other 12 bugs, 4 turned out not to compile when their output was compiled, and 8 have no usable code (the CSV's `checked` column gives the reason for each). Two binding examples, IDEA-122014 and IDEA-97777, go beyond the rule: their reports say what the refactoring offers to do, and we wrote out the result, including a method name the reports do not give.

Both versions of every example compile. In 29 the output differs. In 4 it does not: Eclipse 100846 and NetBeans 7290 behave the same in the reports' own code, Eclipse 77438's bug has no effect on behaviour, and IDEA-142350's methods are empty, so there is nothing to print.

Thirteen binding examples also have a `correct/` folder: the code a correct refactoring would produce, written by us. Each starts from `after/` and fixes only the binding error (for example `foo2((Number) n)` instead of `RenameTest.foo2(n)`), and prints the same as `before/`. IDEA-125934 and NetBeans 7299 have none because no qualifier can reach the captured local variable, and Eclipse 100846 has none because the refactoring should have been refused; in all three the right result is a refusal. Eclipse 77438 has none: its output is already correct, and differs from what Pull Up should produce only in writing `A.VALUE` for `Super.VALUE`. In IDEA-114908, `correct/` keeps the printed text "Foo.foo" from `before/`.

Each example also has a `pairs.txt` (and `pairs-correct.txt` for `correct/`): a few hand-written lines saying which declarations and names correspond between the versions, used by the binding diff (see [`../scripts/README.md`](../scripts/README.md)). [`binding-diff.txt`](binding-diff.txt) is the diff's output for all of them.

In the tables, `after/` is **shown** if the report shows the output code, **described** if it describes the result in words and `after/` applies it, and **reconstructed** if `after/` writes out what the refactoring offers to do.

## Binding-related (17)

| Example | `after/` | Other additions or changes |
|---|---|---|
| `eclipse-100846-change-signature` | described | The report does not say which parameter was added; we add `int i` (any parameter has the same effect). `main()` prints a `MyList`: both versions print `[]`, because the overriding `toString()` only returns `super.toString()`. The binding diff shows the lost override. |
| `eclipse-149775-extract-superclass` | shown | Also declares `Subclass extends Extracted`, the subclass Extract Superclass leaves behind. The StackOverflowError is caught so it can be printed. |
| `eclipse-24941-inline-method` | described | The reporter ran both versions and reports the outputs ("int", then "char"). `goo(int)` prints "int" as in the report's steps; the report's code prints "i". |
| `eclipse-38469-inline-method` | described | The report shows a fragment; the class around it is completed (`Ad` is the enclosing class, as `Ad.this` implies). `after/` follows the report and the maintainer's comment (`super.hashCode()` inside the anonymous class). |
| `eclipse-77438-pull-up` | described | `VALUE` moved from `A` to `Super`, as the report describes; `B` is unchanged. Both versions print `10`: the old qualifier `A.VALUE` still reaches the moved field. The output is correct, but Pull Up should have written `Super.VALUE`. |
| `idea-104417-rename-field` | shown | |
| `idea-114908-move-members` | shown | The StackOverflowError is caught so it can be printed. |
| `idea-122014-extract-method` | reconstructed | The extracted method, with the duplicate in `B.g()` replaced, as the refactoring offers. |
| `idea-124385-anonymous-to-lambda` | shown | Uses the silent variant the reporter describes, where both variables named `data` have the same type; the report's own example uses different types and fails to compile. The first `println` is left out, and the `Runnable` is run directly instead of inside a `Thread`. |
| `idea-125934-rename-field` | described | Calls `m()` on the anonymous object, so that its `println` runs. |
| `idea-144265-convert-to-instance-method` | shown | |
| `idea-151440-move-members` | described | `important()` and `truth` moved from `Three` to `Two`, as the report describes. |
| `idea-83831-rename-method` | shown | |
| `idea-97777-extract-method` | reconstructed | The extracted method, with the first `myTest(...)` call replaced as a duplicate, as the refactoring offers. |
| `netbeans-235564-rename-field` | shown | The report's code, read from a search-engine copy of the report. `Foo.x` is set to 10 instead of left at 0, so that the difference shows (with 0, both versions print 1). |
| `netbeans-7299-rename-field` | shown | NetBeans's output is in the issue's screenshot (`int i;` and `i= i;`). The local `i` is 1 instead of the report's 0, so that the difference shows. |
| `netbeans-7301-rename-method` | shown | NetBeans's output is in the issue's screenshot: the call inside `B.k()` becomes `k()` and binds to `B.k()` itself. In the screenshot, class `B` is declared inside the renamed method rather than beside it as in the issue text; the example follows the text, because with `B` inside the method the program would already recurse before the rename. The StackOverflowError is caught so it can be printed. |

## Not binding-related (16)

| Example | `after/` | Other additions or changes |
|---|---|---|
| `eclipse-44419-inline-method` | shown | The report shows a fragment; the class around it is completed. `fValue1` depends on the clock, so `main()` prints it divided by the current time, rounded: 4 before, 1 after. |
| `eclipse-525917-join-variable-declaration` | shown | `main()` calls `m()` and prints `ok` or the exception. |
| `idea-131261-invert-boolean` | shown | |
| `idea-132706-extract-method` | shown | The `package x;` line is left out. `main()` gives `things` one element with `it = 0.9` and prints `a` after `fool()`. |
| `idea-142350-change-signature` | shown | No `main()`: the report's methods are empty, so passing `1` instead of `n` shows nowhere. Included for the binding diff. |
| `idea-145795-inline-method` | shown | |
| `idea-151634-invert-boolean` | described | The report says the inversion is applied only in the print line. It does not give the new name, so `value` keeps its name. The code is placed in a `main()`. |
| `idea-92815-extract-method` | shown | The report's `array = ...` is an empty array, the case its comments describe. The code is placed in a method `run`, called with `false`. |
| `jdt-1360-inline-method` | described | The report says `synchronized` is lost; `after/` inlines the method's body into `callerMethod()`. Calling `notify()` without holding the lock throws an `IllegalMonitorStateException`. |
| `jdt-348-extract-variable` | shown | The report shows fragments; the class is completed, with a small `Log` class standing in for the logger and two strings in `Lines`. |
| `jdt-39-extract-variable` | shown | `java.util.Local` in the report is corrected to `java.util.Locale`, and "Do other things" becomes `return txt;`. `main()` calls `metaPhone(null)`. |
| `jdt-432-extract-variable` | shown | As `jdt-348-extract-variable`. |
| `jdt-446-convert-to-conditional` | shown | Both versions print `number.getClass() + " = " + number`, as the outputs in the report show; the report's input code prints only `number`. |
| `netbeans-7290-extract-method` | shown | NetBeans's output is in the issue's screenshot. Both versions return the same values: the extracted method has its own `result`, and `calculate()` keeps an unused one. |
| `netbeans-7294-extract-variable` | shown | NetBeans's output is in the issue's screenshot. |
| `netbeans-7297-inline-method` | shown | NetBeans's output is in the issue's screenshot. As `jdt-1360-inline-method`. |
