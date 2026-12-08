// IDEA-97777, Extract Method done correctly: the first call is not a duplicate,
// because there myTest means the List overload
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
        extracted(col, aa, bb);
    }

    private void extracted(Collection col, String aa, String bb) {
        myTest(col, aa, bb);
    }

    public static void main(String[] args) {
        new Overloads().usage();
    }
}
