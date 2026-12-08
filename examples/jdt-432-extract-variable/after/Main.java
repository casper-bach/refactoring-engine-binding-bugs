public class Main {
  static class Log { void warn(String s) { System.out.println(s); } }
  Log log = new Log();

  String[] Lines = { "first line", "second line" };
  int i;
  private void inc() {
  	i++;
  }

  void run() {
    String x= Lines[i];
    log.warn(x);
    log.warn(x);
    inc();
    log.warn(x);
  }

  public static void main(String[] args) {
    new Main().run();
  }
}
