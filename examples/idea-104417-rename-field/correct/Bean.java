// IDEA-104417, done correctly: this. keeps the field. Renaming field isVisible and parameter visible to isEnabled
public class Bean {
    private boolean isEnabled;

    public Bean(boolean isEnabled) {
        this.isEnabled = isEnabled;
    }

    public static void main(String[] args) {
        System.out.println(new Bean(true).isEnabled);
    }
}
