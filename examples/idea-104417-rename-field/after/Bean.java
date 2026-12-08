// IDEA-104417, after renaming field isVisible and parameter visible to isEnabled
public class Bean {
    private boolean isEnabled;

    public Bean(boolean isEnabled) {
        isEnabled = isEnabled;
    }

    public static void main(String[] args) {
        System.out.println(new Bean(true).isEnabled);
    }
}
