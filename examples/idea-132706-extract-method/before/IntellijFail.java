import java.util.List;

public class IntellijFail {
  int a = 1;
  public List<Pojo> things;

  void fool() {
    while(a == 1) {
      Pojo x = things.get(0); // from here

      if(x.it > 0.5) {
        break;
      }

      things.remove(x); // to here

      double y = 2 * x.it;
    }
    a = 2;
  }

  static class Pojo {
    double it;
    Pojo(double w) {
      it = w;
    }
  }

  public static void main(String[] args) {
    IntellijFail f = new IntellijFail();
    f.things = new java.util.ArrayList<>(List.of(new Pojo(0.9)));
    f.fool();
    System.out.println("a = " + f.a);
  }
}
