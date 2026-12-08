public class Main {
    public static void main(String[] args) {
        try {
            new WrongRefactoring().m();
            System.out.println("ok");
        } catch (NullPointerException e) {
            System.out.println("NullPointerException");
        }
    }
}
