// Eclipse bug 149775, before Extract Superclass on Subclass
class ExistingSuper {
    void method() {
        System.out.println("ExistingSuper.method");
    }
}

class Subclass extends ExistingSuper {
    @Override
    void method() {
        super.method();
    }
}

public class Main {
    public static void main(String[] args) {
        new Subclass().method();
    }
}
