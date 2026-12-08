// IDEA-124385, after Replace anonymous class with lambda
// Done correctly: the use is renamed to data1 as well.
public class Test {
    public void testLambdaConversionBug() {
        Integer data = 0;
        Runnable r = () -> {
            {
                Integer data1 = 1;
                System.out.println(data1.longValue());
            }
        };
        r.run();
    }

    public static void main(String[] args) {
        new Test().testLambdaConversionBug();
    }
}
