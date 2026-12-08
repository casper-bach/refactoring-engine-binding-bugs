public class Example {
            void run(boolean someCondition) {
                Object[] array = new Object[0];
                if (someCondition) {
                    // assert array.length == 1;
                    System.out.println(array[0]);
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
