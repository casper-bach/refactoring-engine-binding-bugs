public class Example {
            void run(boolean someCondition) {
                Object[] array = new Object[0];
                doSomething(someCondition, array[0]);
            }

            private void doSomething(boolean someCondition, Object x) {
                if (someCondition) {
                    // assert array.length == 1;
                    System.out.println(x);
                } else {
                    // assert array.length == 0;
                    System.out.println("Nothing");
                }
            }

            public static void main(String[] args) {
                try {
                    new Example().run(false);
                } catch (ArrayIndexOutOfBoundsException e) {
                    System.out.println("ArrayIndexOutOfBoundsException");
                }
            }
}
