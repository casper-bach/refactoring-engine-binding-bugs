public class Main {
  static class Log { void warn(String s) { System.out.println(s); } }
  Log log = new Log();

  String[] Lines = { "first line", "second line" };
  int i;
  private String foo(String msg) {
  	return msg+": "+ Lines[i++];
  }

  void run() {
    String foo= foo("Format warning");
    log.warn(foo);
    log.warn(foo);
  }

  public static void main(String[] args) {
    new Main().run();
  }
}
