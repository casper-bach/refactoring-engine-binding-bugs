// IDEA-124385, after Replace anonymous class with lambda
// The inner declaration is renamed to data1, but its use still says data.
public class Test {
    public void testLambdaConversionBug() {
        Integer data = 0;
        Runnable r = () -> {
            {
                Integer data1 = 1;
                System.out.println(data.longValue());
            }
        };
        r.run();
    }

    public static void main(String[] args) {
        new Test().testLambdaConversionBug();
    }
}
