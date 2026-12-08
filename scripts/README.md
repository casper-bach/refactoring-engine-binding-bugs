# Scripts

- [`summarize.py`](summarize.py) recomputes the numbers in the main README from `data/classification.csv`, plus Wang et al.'s labels fetched from their repository. Run `python3 scripts/summarize.py` (needs pandas).
- [`binding_diff.py`](binding_diff.py) and [`BindingDump.java`](BindingDump.java) are the **binding diff**, described below.

Like the rest of the repository, these scripts were written by Claude Opus 5.5 and are dedicated to the public domain (CC0).

## The binding diff

### What it does

A refactoring preserves name binding if every name in the output refers to the same declaration as in the input, or to that declaration's intended new name. The binding diff checks this for one pair of programs, the code before and after a refactoring. It reports every name that now refers to a different declaration, or to the same member on a different object, and every method that now overrides something else (or nothing, where it overrode a method before).

It needs two kinds of information:

- **What each name refers to.** The Java compiler answers this (`BindingDump.java`), so this part is exact.
- **Which name in `after` corresponds to which in `before`.** This is written by hand, in a short `pairs.txt` next to the code. Two automatic rules cover unchanged code; nothing is guessed.

### Running it

You need Python 3.8 or later and a JDK 17 or later with `java` on the path. There is nothing to install. Run the commands from the repository's root folder:

```
python3 scripts/binding_diff.py examples/netbeans-235564-rename-field
```

```
netbeans-235564-rename-field: 1 of 14 names compared refer to something else (0 paired in pairs.txt, 14 on unchanged lines), 0 of 1 methods override something else; not compared: 0 names before, 0 after
  line 9 -> 9  `x`  [captured] now refers to Foo.Inner.x, not Foo.x
netbeans-235564-rename-field (correct version): 0 of 14 names compared refer to something else (2 paired in pairs-correct.txt, 12 on unchanged lines), 0 of 1 methods override something else; not compared: 0 names before, 2 after
```

`python3 scripts/binding_diff.py examples/` checks all 33 examples (one to two minutes). The output is in [`../examples/binding-diff.txt`](../examples/binding-diff.txt).

### A case

```
my-case/
  before/            the program before the refactoring (any number of .java files; subfolders are fine)
  after/             the program after it
  pairs.txt          which declarations and names correspond (see below)
  correct/           optional: what a correct refactoring would produce
  pairs-correct.txt  optional: the same, for correct/
```

Both versions must compile. For code that needs libraries, add `--cp lib.jar` (passed to javac as `-classpath`).

### The pairs file

Two kinds of lines, plus comments (a line starting with `#`):

```
decl <declaration before> -> <declaration after>
name <line>:<name>[#k] -> <line>:<name>[#k]
```

- **`decl`** names the counterpart of a declaration that was renamed, moved or otherwise changed. Declarations are written as `--list` prints them: for example `Bean.isVisible`, `RenameTest.foo1(Number)`, or `parameter visible of Bean.new Bean(boolean)`. Run `python3 scripts/binding_diff.py --list my-case/before` to see them.
- **`name`** pairs one occurrence of a name in `before` with one in `after`, by line number. `#k` picks the k-th occurrence of that name on the line (default 1). If a case has several files, write `File.java:line:name`. `this` and `super` can be paired with each other.

Two rules apply automatically, so unchanged code needs no lines:

1. **Unchanged declarations.** A declaration with the same kind, name and signature under the counterpart of its owner is its own counterpart, if it is the only one there. An anonymous class has no name, so its supertype is used instead.
2. **Unchanged lines.** Within a pair of corresponding methods (or classes, for code outside methods), lines that are identical once the declared renames are applied are paired by a standard line diff, and their names are paired in order.

Every other name is left unpaired and listed as not compared.

**Example.** A parameter `amount` is renamed to `balance`, so `balance = balance + amount` becomes `balance = balance + balance`. The code still compiles, but `deposit` no longer changes the balance. Copy and paste this into a terminal:

```
mkdir -p my-case/before my-case/after
cat > my-case/before/Account.java <<'END'
public class Account {
    int balance = 100;

    void deposit(int amount) {
        balance = balance + amount;
    }
}
END
cat > my-case/after/Account.java <<'END'
public class Account {
    int balance = 100;

    void deposit(int balance) {
        balance = balance + balance;
    }
}
END
echo 'decl parameter amount of Account.deposit(int) -> parameter balance of Account.deposit(int)' > my-case/pairs.txt
python3 scripts/binding_diff.py my-case
```

```
my-case: 2 of 3 names compared refer to something else (0 paired in pairs.txt, 3 on unchanged lines), 0 of 1 methods override something else; not compared: 0 names before, 0 after
  line 5 -> 5  `balance`  [captured] now refers to parameter balance of Account.deposit(int), not Account.balance
  line 5 -> 5  `balance`  [captured] now refers to parameter balance of Account.deposit(int), not Account.balance
```

One `decl` line is enough here. With the rename declared, line 5 reads the same in both versions, so its names are paired automatically, and the compiler shows that two of them now mean the parameter.

The pairs files of the 33 examples are good further models: renames need only `decl` lines, while extract, inline and move need a few `name` lines for the code that moved. Where an extracted method takes a value as a parameter, the name in the moved code is paired with the argument at the new call (`idea-92815-extract-method`); where one new variable replaces several copies of an expression, each copy is paired with the one expression that remains (`jdt-432-extract-variable`).

### What is compared

- **The declaration.** A paired name should refer to the counterpart of what it referred to before; a library declaration is its own counterpart. A name whose declaration no longer exists, such as a call to an inlined method, is skipped.
- **The object.** For a member used through `this` (with or without writing it), and for `this` and `super` themselves, the object should be an instance of the counterpart of the same class. Exception: if the method containing the name was itself moved to another class, `this` moves with it.
- **What each method overrides.** An instance method with a counterpart should override the counterparts of the methods it overrode before, as javac's `Elements.overrides` decides. A method that overrode a method that no longer exists is skipped. This catches a lost override even where no call to the method appears in the code.

### Reading the output

Each case gets one summary line: how many paired names now refer to something else, how many pairs came from the pairs file and how many from unchanged lines, how many methods now override something else, and how many names were not compared. Then comes one line per change: its line before and after, the name as it appears after, a kind, and what the name refers to (or the method overrides) now versus before. `-v` also lists every pair, where it came from, and every name not compared.

The kinds are descriptive labels from a few simple rules:
- *other overload*: the same method name, but a different overload is chosen.
- *captured*: a nearer declaration with the same name now wins, for example an inner class's field, a parameter, or a member declared in the class itself.
- *other object*: the same member, but on a different `this`; or `this`/`super` now means an instance of another class.
- *overriding method*: a call now reaches the overriding method instead of the superclass method.
- *name not updated*: the declaration was renamed but this use of it was not, so the old name now refers to something else.
- *other declaration*: anything else.
- *override lost*, *override introduced*, *overrides something else*: for a method, what it overrides now versus before.

### How names are resolved (`BindingDump.java`)

The script runs javac through its public API (`javax.tools` and `com.sun.source`, the API that annotation processors and IDE plugins use): `parse()`, then `analyze()`. That runs the compiler's ordinary attribution, which includes name resolution, overload resolution and implicit qualifiers.

For every simple name, qualified name, method reference and constructor call in the syntax tree, it then asks `Trees.getElement` which declaration javac chose. Within one compilation, javac's symbols are unique objects, so they serve as identities for declarations. The script uses no compiler internals, reflection or instrumentation.

Three things are worked out on top of that, because the API doesn't provide them directly:
- **Name positions.** The API gives where a declaration starts, not where its name is, so the name is found by searching inside the declaration's text.
- **Implicit receivers.** For an instance member used without a qualifier, such as `setBackground(c)`, or with `this.`/`Outer.this.`, the receiver is the class whose object it is used on. For an unqualified member, that's the innermost enclosing class that has it as a member (`Elements.getAllMembers`). This follows Java's rules (JLS §6.5.6.1, §15.12.1) closely but not formally.
- **Synthetic code is skipped.** That covers default constructors and the implicit `super()` call in a constructor.

`java scripts/BindingDump.java DIR [javac options]` can also be used on its own. It compiles every `.java` file under `DIR` and prints a JSON "binding map" of the program:

| Field | Contents |
|---|---|
| `errors` | Compile errors (the diff needs none). |
| `files` | File path → source text. |
| `decls` | One entry per declaration: `id`, `kind` (javac's `ElementKind`), `name`, `sig` (parameter types, or the variable's type), `static`, `file`, `pos` (offset of the name, in UTF-16 units as javac counts), `start`/`end` (the declaration's extent), `owner` (id of the enclosing declaration), `supers` (for classes: all supertypes), `overrides` (for instance methods: the methods it overrides, nearest supertype first), `desc` (readable description, as used in `pairs.txt`). |
| `refs` | One entry per occurrence of a name: `file`, `pos`, `name`, `kind` (`name`, `new`, `this` or `super`), `decl` (the declaration javac resolved it to), `receiver` (for an instance member used unqualified or as `this.x`/`Outer.this.x`: the class whose object it is used on), `kwclass` (for `this`/`super`: the class whose instance it means), and `method`/`class` (where the name occurs). |

Ids are `d0`, `d1`, … for declarations in the given source; `lib:<description>` for declarations in the JDK or on the classpath; and `ctor:<class id>` for default constructors.

### Limits

- **The pairs are only as good as the pairs file.** A wrong pair gives a wrong result. The file is short, though, and `-v` shows every pair, so each result can be checked against the two programs.
- **Both versions must compile**, with the same classpath.
- **Not compared:** names that are not paired, and anything in comments, Javadoc or strings. A variable that a refactoring splits in two (a local that an extracted method gets its own copy of) has no single counterpart, so its uses in the moved code are left unpaired. New methods, which have no counterpart, are not checked for overriding.
- **Receivers are approximate.** They follow Java's rules closely but not formally.

### Reusing the idea

A refactoring engine knows which code it turned into which, so it could write the pairs itself. With those pairs, this check could run automatically before the engine applies a change.
