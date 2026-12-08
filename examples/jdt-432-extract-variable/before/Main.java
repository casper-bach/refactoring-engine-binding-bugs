public class Main {
  static class Log { void warn(String s) { System.out.println(s); } }
  Log log = new Log();

  String[] Lines = { "first line", "second line" };
  int i;
  private void inc() {
  	i++;
  }

  void run() {
    log.warn(Lines[i]);
    log.warn(Lines[i]);
    inc();
    log.warn(Lines[i]);
  }

  public static void main(String[] args) {
    new Main().run();
  }
}
