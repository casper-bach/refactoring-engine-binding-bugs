// Eclipse bug 24941, Inline Method done correctly: the cast keeps the call on goo(int)
public class Woo {
    static void goo(char c) {
        System.out.println("char");
    }

    static void goo(int i) {
        System.out.println("int");
    }

    public static void main(String[] args) {
        goo((int) 'a');
    }
}
