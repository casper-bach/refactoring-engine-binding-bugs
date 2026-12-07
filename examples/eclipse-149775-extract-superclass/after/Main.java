class ExistingSuper { void method(){ System.out.println("ExistingSuper.method"); } }
class Extracted extends ExistingSuper { public Extracted(){ super(); } @Override void method(){ this.method(); } }
class Subclass extends Extracted { }
public class Main { public static void main(String[] a){ try { new Subclass().method(); } catch (StackOverflowError e) { System.out.println("StackOverflowError"); } } }
