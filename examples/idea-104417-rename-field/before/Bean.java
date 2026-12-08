// IDEA-104417, before renaming field isVisible and parameter visible to isEnabled
public class Bean {
    private boolean isVisible;

    public Bean(boolean visible) {
        isVisible = visible;
    }

    public static void main(String[] args) {
        System.out.println(new Bean(true).isVisible);
    }
}
