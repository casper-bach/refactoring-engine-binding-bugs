# Runnable examples

Each folder holds the code from one bug report: `before/` is the input program, `after/` is the
output the engine produced as shown or described in the report. Where the report's code had no
`main()`, a minimal one (and print statements) was added so that the change is visible. For
Eclipse 149775 the `after/` file also declares `Subclass extends Extracted`, the subclass left
by Extract Superclass, and catches the StackOverflowError so it can be printed. The
refactored parts are unchanged. For Eclipse 24941 the report describes the output in words
(`goo(foo())` becomes `goo('a')`); the `after/` file writes that out.

Run all five with `./run_examples.sh` (JDK 11 or later).
