class OriginalClass {
    public void test() {
        int[] arrs = {1,2,3};
        int a = 0;
        int localVar = arrs[a];
        // extract variable: arrs[a]
        System.out.println(localVar);
        a++;
        System.out.println(localVar);
        a++;
        System.out.println(localVar);
    }
}
