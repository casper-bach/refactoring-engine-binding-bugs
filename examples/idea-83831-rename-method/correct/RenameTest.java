// IDEA-83831, renaming foo1 to foo2 done correctly: the cast keeps the call on foo2(Number)
class RenameTest {
    static void foo2(Number n) {
        System.out.println("1");
    }

    static void foo2(Long i) {
        System.out.println("2");
    }

    public static void main(String[] args) {
        long n = 0;
        foo2((Number) n);
    }
}
