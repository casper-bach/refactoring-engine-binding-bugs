// IDEA-151440, after moving important() and truth from Three to Two
class One {
    static boolean truth = true;

    static void important() {
        System.out.println(1);
    }
}

class Two extends One {
    static boolean truth = false;

    Two() {
        important();
        System.out.println(truth);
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
