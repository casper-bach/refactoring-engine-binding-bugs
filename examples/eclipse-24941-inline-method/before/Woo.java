// Eclipse bug 24941, before Inline Method on foo()
public class Woo {
    static void goo(char c) {
        System.out.println("char");
    }

    static void goo(int i) {
        System.out.println("int");
    }

    static int foo() {
        return 'a';
    }

    public static void main(String[] args) {
        goo(foo());
    }
}
