// IDEA-151440, before moving important() and truth from Three to Two
class One {
    static boolean truth = true;

    static void important() {
        System.out.println(1);
    }
}

class Two extends One {
    Two() {
        important();
        System.out.println(truth);
    }
}

class Three {
    static boolean truth = false;

    static void important() {
        System.out.println(2);
    }
}

public class Main {
    public static void main(String[] args) {
        new Two();
    }
}
