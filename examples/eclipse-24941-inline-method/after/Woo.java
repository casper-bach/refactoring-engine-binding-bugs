// Eclipse bug 24941, after Inline Method on foo()
public class Woo {
    static void goo(char c) {
        System.out.println("char");
    }

    static void goo(int i) {
        System.out.println("int");
    }

    public static void main(String[] args) {
        goo('a');
    }
}
