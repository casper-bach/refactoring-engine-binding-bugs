// IDEA-83831, after renaming foo1 to foo2
class RenameTest {
    static void foo2(Number n) {
        System.out.println("1");
    }

    static void foo2(Long i) {
        System.out.println("2");
    }

    public static void main(String[] args) {
        long n = 0;
        RenameTest.foo2(n);
    }
}
