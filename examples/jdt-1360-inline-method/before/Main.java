public class Main {
    public static void main(String[] args) throws InterruptedException {
        try {
            new OriginalClass().callerMethod();
            System.out.println("ok");
        } catch (IllegalMonitorStateException e) {
            System.out.println("IllegalMonitorStateException");
        }
    }
}
