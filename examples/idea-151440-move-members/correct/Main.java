// IDEA-151440, done correctly: qualified calls keep reaching One's members
class One {
    static boolean truth = true;

    static void important() {
        System.out.println(1);
    }
}

class Two extends One {
    static boolean truth = false;

    Two() {
        One.important();
        System.out.println(One.truth);
    }

    static void important() {
        System.out.println(2);
    }
}

class Three {
}

public class Main {
    public static void main(String[] args) {
        new Two();
    }
}
