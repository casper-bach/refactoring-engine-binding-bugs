// IDEA-97777, before Extract Method on the last myTest(...) call
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class Overloads {
    public void myTest(List list, String s1, String s2) {
        System.out.println("List");
    }

    public void myTest(Collection list, String s1, String s2) {
        System.out.println("Collection");
    }

    public void usage() {
        List list = new ArrayList();
        String aa = "AA";
        String bb = "bb";
        myTest(list, aa, bb);
        Collection col = new ArrayList();
        myTest(col, aa, bb);
    }

    public static void main(String[] args) {
        new Overloads().usage();
    }
}
