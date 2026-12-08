// IDEA-122014, Extract Method done correctly: g()'s identical code is not a duplicate,
// because there setBackground means B's method
import java.awt.Color;
import javax.swing.JComponent;

public class A extends JComponent {
    private void f() {
        extracted();
    }

    private void extracted() {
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
