class A { protected final int b = 1; }
public class B { void main(){ final int b = 2; new A(){ void m(){ System.out.println(b); } }.m(); } public static void main(String[] x){ new B().main(); } }
