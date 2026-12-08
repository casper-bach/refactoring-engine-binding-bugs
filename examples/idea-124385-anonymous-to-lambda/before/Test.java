// IDEA-124385, before Replace anonymous class with lambda
// Variant described in the report: both variables named data have the same type.
public class Test {
    public void testLambdaConversionBug() {
        Integer data = 0;
        Runnable r = new Runnable() {
            @Override
            public void run() {
                {
                    Integer data = 1;
                    System.out.println(data.longValue());
                }
            }
        };
        r.run();
    }

    public static void main(String[] args) {
        new Test().testLambdaConversionBug();
    }
}
