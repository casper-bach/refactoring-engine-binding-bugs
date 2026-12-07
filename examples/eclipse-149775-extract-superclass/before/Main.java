class ExistingSuper { void method(){ System.out.println("ExistingSuper.method"); } }
class Subclass extends ExistingSuper { @Override void method(){ super.method(); } }
public class Main { public static void main(String[] a){ new Subclass().method(); } }
