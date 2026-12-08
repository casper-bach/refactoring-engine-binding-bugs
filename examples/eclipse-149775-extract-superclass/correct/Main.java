// Eclipse bug 149775, Extract Superclass done correctly: super.method() keeps calling ExistingSuper.method()
class ExistingSuper {
    void method() {
        System.out.println("ExistingSuper.method");
    }
}

class Extracted extends ExistingSuper {
    public Extracted() {
        super();
    }

    @Override
    void method() {
        super.method();
    }
}

class Subclass extends Extracted {
}

public class Main {
    public static void main(String[] args) {
        try {
            new Subclass().method();
        } catch (StackOverflowError e) {
            System.out.println("StackOverflowError");
        }
    }
}
