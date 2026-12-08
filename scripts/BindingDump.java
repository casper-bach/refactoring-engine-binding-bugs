// BindingDump: asks javac which declaration every name in a set of Java files refers to.
//
// Usage: java BindingDump.java <dir> [javac options, e.g. -classpath lib.jar]
// Compiles every .java file under <dir> (subfolders included) and prints JSON with the
// declarations, the references and the source text. Used by binding_diff.py; see scripts/README.md.
// Requires JDK 17 or later (uses only the public javax.tools / com.sun.source APIs).

import com.sun.source.tree.*;
import com.sun.source.util.*;

import javax.lang.model.element.*;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class BindingDump {
    static Trees trees;
    static Elements els;
    static Types types;
    static SourcePositions sp;

    static final Map<Element, Integer> ids = new IdentityHashMap<>();
    static final List<String> declJson = new ArrayList<>();
    static final List<Element> declEls = new ArrayList<>();
    static final List<String> refJson = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        Path dir = Paths.get(args[0]).toAbsolutePath().normalize();
        List<Path> files;
        try (var s = Files.walk(dir)) {
            files = s.filter(p -> p.toString().endsWith(".java")).sorted().collect(Collectors.toList());
        }
        List<String> options = new ArrayList<>(List.of("-proc:none"));
        options.addAll(Arrays.asList(args).subList(1, args.length));
        JavaCompiler jc = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager fm = jc.getStandardFileManager(null, null, StandardCharsets.UTF_8);
        DiagnosticCollector<JavaFileObject> diags = new DiagnosticCollector<>();
        JavacTask task = (JavacTask) jc.getTask(null, fm, diags, options, null,
                fm.getJavaFileObjectsFromPaths(files));
        Iterable<? extends CompilationUnitTree> units = task.parse();
        task.analyze();
        trees = Trees.instance(task);
        els = task.getElements();
        types = task.getTypes();
        sp = trees.getSourcePositions();

        List<String> errors = new ArrayList<>();
        for (Diagnostic<? extends JavaFileObject> d : diags.getDiagnostics())
            if (d.getKind() == Diagnostic.Kind.ERROR) errors.add(q(d.getMessage(Locale.ROOT)));

        List<String> fileJson = new ArrayList<>();
        for (CompilationUnitTree cu : units) {
            String name = dir.relativize(Paths.get(cu.getSourceFile().toUri()).toAbsolutePath().normalize()).toString().replace('\\', '/');
            String src = cu.getSourceFile().getCharContent(true).toString();
            fileJson.add(q(name) + ":" + q(src));
            new DeclScanner(cu, name, src).scan(cu, null);
        }
        // Supertypes and overridden methods, once every declaration has its id.
        for (int k = 0; k < declJson.size(); k++)
            declJson.set(k, "{\"supers\":[" + supers(declEls.get(k)) + "],\"overrides\":[" + overrides(declEls.get(k)) + "],"
                    + declJson.get(k).substring(1));
        for (CompilationUnitTree cu : units) {
            String name = dir.relativize(Paths.get(cu.getSourceFile().toUri()).toAbsolutePath().normalize()).toString().replace('\\', '/');
            String src = cu.getSourceFile().getCharContent(true).toString();
            new RefScanner(cu, name, src).scan(cu, null);
        }
        System.out.println("{\"errors\":[" + String.join(",", errors) + "],\n\"files\":{" + String.join(",", fileJson)
                + "},\n\"decls\":[\n" + String.join(",\n", declJson) + "],\n\"refs\":[\n" + String.join(",\n", refJson) + "]}");
    }

    // ---------- helpers ----------

    static String q(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c)); else b.append(c);
            }
        }
        return b.append('"').toString();
    }

    static String id(Element e) {
        if (e == null) return "null";
        if (e.getKind() == ElementKind.CONSTRUCTOR && els.getOrigin(e) == Elements.Origin.MANDATED) {
            String c = id(e.getEnclosingElement());
            return q("ctor:" + c.substring(1, c.length() - 1));
        }
        Integer i = ids.get(e);
        if (i != null) return q("d" + i);
        return q("lib:" + desc(e));
    }

    // All supertypes of a type, nearest first.
    static String supers(Element e) {
        if (!(e instanceof TypeElement)) return "";
        List<String> sup = new ArrayList<>();
        Deque<TypeMirror> todo = new ArrayDeque<>(types.directSupertypes(e.asType()));
        Set<Element> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            Element se = types.asElement(todo.pop());
            if (se == null || !seen.add(se)) continue;
            sup.add(id(se));
            todo.addAll(types.directSupertypes(se.asType()));
        }
        return String.join(",", sup);
    }

    // The methods an instance method overrides (javac's Elements.overrides), nearest supertype first.
    static String overrides(Element e) {
        if (e.getKind() != ElementKind.METHOD || e.getModifiers().contains(Modifier.STATIC)) return "";
        ExecutableElement m = (ExecutableElement) e;
        TypeElement owner = (TypeElement) m.getEnclosingElement();
        List<String> out = new ArrayList<>();
        Deque<TypeMirror> todo = new ArrayDeque<>(types.directSupertypes(owner.asType()));
        Set<Element> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            Element se = types.asElement(todo.pop());
            if (se == null || !seen.add(se)) continue;
            for (Element sm : se.getEnclosedElements())
                if (sm.getKind() == ElementKind.METHOD && sm.getSimpleName().equals(m.getSimpleName())
                        && els.overrides(m, (ExecutableElement) sm, owner))
                    out.add(id(sm));
            todo.addAll(types.directSupertypes(se.asType()));
        }
        return String.join(",", out);
    }

    static String simpleType(TypeMirror t) {
        String s = types.erasure(t).toString();
        int lt = s.indexOf('<');
        if (lt >= 0) s = s.substring(0, lt);
        int dot = s.lastIndexOf('.');
        return dot >= 0 ? s.substring(dot + 1) : s;
    }

    static String desc(Element e) {
        if (e == null) return "?";
        switch (e.getKind()) {
            case PACKAGE:
                return "package " + ((PackageElement) e).getQualifiedName();
            case CLASS: case INTERFACE: case ENUM: case ANNOTATION_TYPE: case RECORD: {
                TypeElement t = (TypeElement) e;
                if (t.getNestingKind() == NestingKind.ANONYMOUS)
                    return "anonymous " + simpleType(t.getSuperclass().toString().equals("java.lang.Object") && !t.getInterfaces().isEmpty()
                            ? t.getInterfaces().get(0) : t.getSuperclass()) + " in " + desc(t.getEnclosingElement());
                if (t.getNestingKind() == NestingKind.LOCAL)
                    return t.getSimpleName() + " (local class in " + desc(t.getEnclosingElement()) + ")";
                return t.getQualifiedName().toString();
            }
            case METHOD: case CONSTRUCTOR: {
                ExecutableElement m = (ExecutableElement) e;
                String n = m.getKind() == ElementKind.CONSTRUCTOR ? "new " + m.getEnclosingElement().getSimpleName()
                        : m.getSimpleName().toString();
                String ps = m.getParameters().stream().map(p -> simpleType(p.asType())).collect(Collectors.joining(", "));
                return desc(m.getEnclosingElement()) + "." + n + "(" + ps + ")";
            }
            case FIELD: case ENUM_CONSTANT:
                return desc(e.getEnclosingElement()) + "." + e.getSimpleName();
            case PARAMETER:
                return "parameter " + e.getSimpleName() + " of " + desc(e.getEnclosingElement());
            case LOCAL_VARIABLE: case EXCEPTION_PARAMETER: case RESOURCE_VARIABLE:
                return "local variable " + e.getSimpleName() + " in " + desc(e.getEnclosingElement());
            default:
                return e.getKind() + " " + e.getSimpleName();
        }
    }

    static int find(String src, Pattern p, int from, int to) {
        Matcher m = p.matcher(src);
        m.region(Math.max(0, from), Math.min(src.length(), Math.max(from, to)));
        return m.find() ? m.start(1) : -1;
    }

    static Element innermostClass(TreePath path) {
        for (TreePath p = path; p != null; p = p.getParentPath())
            if (p.getLeaf() instanceof ClassTree) return trees.getElement(p);
        return null;
    }

    static Element innermostMethod(TreePath path) {
        for (TreePath p = path; p != null; p = p.getParentPath()) {
            if (p.getLeaf() instanceof MethodTree) return trees.getElement(p);
            if (p.getLeaf() instanceof ClassTree) return trees.getElement(p); // field initialiser: the class itself
        }
        return null;
    }

    // ---------- declarations ----------

    static class DeclScanner extends TreePathScanner<Void, Void> {
        final CompilationUnitTree cu; final String file; final String src;
        DeclScanner(CompilationUnitTree cu, String file, String src) { this.cu = cu; this.file = file; this.src = src; }

        @Override public Void visitClass(ClassTree t, Void v) {
            Element e = trees.getElement(getCurrentPath());
            int pos;
            if (t.getSimpleName().length() == 0) {
                Tree parent = getCurrentPath().getParentPath().getLeaf();
                int start = (int) sp.getStartPosition(cu, parent);
                pos = find(src, Pattern.compile("\\b(new)\\b"), start, (int) sp.getEndPosition(cu, parent));
            } else {
                pos = find(src, Pattern.compile("\\b(?:class|interface|enum|record|@interface)\\s+(" + Pattern.quote(t.getSimpleName().toString()) + ")\\b"),
                        (int) sp.getStartPosition(cu, t), (int) sp.getEndPosition(cu, t));
            }
            record(e, pos, t);
            return super.visitClass(t, v);
        }

        @Override public Void visitMethod(MethodTree t, Void v) {
            Element e = trees.getElement(getCurrentPath());
            if (e != null && els.getOrigin(e) == Elements.Origin.MANDATED) return null; // default constructor
            int start = (int) sp.getStartPosition(cu, t);
            int from = start;
            String name = t.getName().toString();
            if (name.equals("<init>")) name = e.getEnclosingElement().getSimpleName().toString();
            else if (t.getReturnType() != null && sp.getEndPosition(cu, t.getReturnType()) > 0)
                from = (int) sp.getEndPosition(cu, t.getReturnType());
            int pos = find(src, Pattern.compile("\\b(" + Pattern.quote(name) + ")\\s*\\("), from, (int) sp.getEndPosition(cu, t));
            record(e, pos, t);
            return super.visitMethod(t, v);
        }

        @Override public Void visitVariable(VariableTree t, Void v) {
            Element e = trees.getElement(getCurrentPath());
            int start = (int) sp.getStartPosition(cu, t);
            int from = start;
            if (t.getType() != null && sp.getEndPosition(cu, t.getType()) > start) from = (int) sp.getEndPosition(cu, t.getType());
            int end = (int) sp.getEndPosition(cu, t);
            if (end < 0) end = src.length();
            int pos = find(src, Pattern.compile("\\b(" + Pattern.quote(t.getName().toString()) + ")\\b"), from, end);
            record(e, pos, t);
            return super.visitVariable(t, v);
        }

        void record(Element e, int pos, Tree t) {
            if (e == null || pos < 0 || ids.containsKey(e)) return;
            int i = ids.size();
            ids.put(e, i);
            Element owner = e.getEnclosingElement();
            boolean isStatic = e.getModifiers().contains(Modifier.STATIC);
            String sig = "";
            if (e instanceof ExecutableElement)
                sig = ((ExecutableElement) e).getParameters().stream().map(p -> simpleType(p.asType())).collect(Collectors.joining(","));
            else if (e instanceof VariableElement)
                sig = simpleType(e.asType());
            String name = e.getSimpleName().toString();
            if (e.getKind() == ElementKind.CONSTRUCTOR) name = owner.getSimpleName().toString();
            declEls.add(e);
            declJson.add("{\"id\":" + q("d" + i) + ",\"kind\":" + q(e.getKind().toString()) + ",\"name\":" + q(name)
                    + ",\"sig\":" + q(sig) + ",\"static\":" + isStatic + ",\"file\":" + q(file) + ",\"pos\":" + pos
                    + ",\"start\":" + sp.getStartPosition(cu, t) + ",\"end\":" + sp.getEndPosition(cu, t)
                    + ",\"owner\":" + id(owner) + ",\"desc\":" + q(desc(e)) + "}");
        }
    }

    // ---------- references ----------

    static class RefScanner extends TreePathScanner<Void, Void> {
        final CompilationUnitTree cu; final String file; final String src;
        RefScanner(CompilationUnitTree cu, String file, String src) { this.cu = cu; this.file = file; this.src = src; }

        void ref(String name, int pos, Element e, Element receiver, Element kwClass, String kind) {
            if (pos < 0 || !src.startsWith(name, pos)) return; // e.g. the implicit super() in a constructor
            Element m = innermostMethod(getCurrentPath());
            Element c = innermostClass(getCurrentPath());
            refJson.add("{\"file\":" + q(file) + ",\"pos\":" + pos + ",\"name\":" + q(name) + ",\"kind\":" + q(kind)
                    + ",\"decl\":" + id(e) + ",\"receiver\":" + (receiver == null ? "null" : id(receiver))
                    + ",\"kwclass\":" + (kwClass == null ? "null" : id(kwClass))
                    + ",\"method\":" + id(m) + ",\"class\":" + id(c) + "}");
        }

        Element implicitReceiver(Element e) {
            if (e == null) return null;
            ElementKind k = e.getKind();
            if (!(k == ElementKind.FIELD || k == ElementKind.METHOD)) return null;
            if (e.getModifiers().contains(Modifier.STATIC)) return null;
            for (TreePath p = getCurrentPath(); p != null; p = p.getParentPath()) {
                if (p.getLeaf() instanceof ClassTree) {
                    TypeElement c = (TypeElement) trees.getElement(p);
                    if (c != null && els.getAllMembers(c).contains(e)) return c;
                }
            }
            return null;
        }

        @Override public Void visitMethod(MethodTree t, Void v) {
            Element e = trees.getElement(getCurrentPath());
            if (e != null && els.getOrigin(e) == Elements.Origin.MANDATED) return null; // default constructor
            return super.visitMethod(t, v);
        }

        @Override public Void visitIdentifier(IdentifierTree t, Void v) {
            String n = t.getName().toString();
            Element e = trees.getElement(getCurrentPath());
            int pos = (int) sp.getStartPosition(cu, t);
            if ((n.equals("this") || n.equals("super")) && (e == null || e.getKind() != ElementKind.CONSTRUCTOR)) {
                ref(n, pos, null, null, innermostClass(getCurrentPath()), n);
            } else if (e != null) {
                ref(n, pos, e, implicitReceiver(e), null, "name");
            }
            return super.visitIdentifier(t, v);
        }

        @Override public Void visitMemberSelect(MemberSelectTree t, Void v) {
            String n = t.getIdentifier().toString();
            int end = (int) sp.getEndPosition(cu, t);
            int pos = end - n.length();
            if (n.equals("this") || n.equals("super")) {
                Element cls = trees.getElement(new TreePath(getCurrentPath(), t.getExpression()));
                ref(n, pos, null, null, cls, n);
            } else if (!n.equals("class")) {
                Element e = trees.getElement(getCurrentPath());
                // an explicit `this.x` or `Outer.this.x` names the object, like an implicit receiver
                Element recv = null;
                ExpressionTree q = t.getExpression();
                if (q instanceof IdentifierTree && ((IdentifierTree) q).getName().contentEquals("this"))
                    recv = innermostClass(getCurrentPath());
                else if (q instanceof MemberSelectTree && ((MemberSelectTree) q).getIdentifier().contentEquals("this"))
                    recv = trees.getElement(new TreePath(new TreePath(getCurrentPath(), q), ((MemberSelectTree) q).getExpression()));
                if (e != null) ref(n, pos, e, recv, null, "name");
            }
            return super.visitMemberSelect(t, v);
        }

        @Override public Void visitMemberReference(MemberReferenceTree t, Void v) {
            String n = t.getName().toString();
            Element e = trees.getElement(getCurrentPath());
            int end = (int) sp.getEndPosition(cu, t);
            if (e != null && !n.equals("<init>")) ref(n, end - n.length(), e, null, null, "name");
            return super.visitMemberReference(t, v);
        }

        @Override public Void visitNewClass(NewClassTree t, Void v) {
            Element e = trees.getElement(getCurrentPath());
            int start = (int) sp.getStartPosition(cu, t);
            int pos = find(src, Pattern.compile("\\b(new)\\b"), start, (int) sp.getEndPosition(cu, t));
            if (e != null) ref("new", pos, e, null, null, "new");
            return super.visitNewClass(t, v);
        }
    }
}
