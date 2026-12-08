// IDEA-122014, before Extract Method on the body of f()
import java.awt.Color;
import javax.swing.JComponent;

public class A extends JComponent {
    private void f() {
        Color c = Color.RED;
        setBackground(c);
    }

    private class B extends JComponent {
        void g() {
            Color c = Color.RED;
            setBackground(c);
        }
    }

    public static void main(String[] args) {
        A a = new A();
        B b = a.new B();
        b.g();
        System.out.println(Color.RED.equals(b.getBackground()) ? "B turned red" : "A turned red");
    }
}
