public class Main {
   public String metaPhone(final String txt){
       boolean hard = false;
       int length = txt.length();
       if(txt == null || length == 0){
           return "";
       }
       if(length == 1){
           return txt.toUpperCase(java.util.Locale.ENGLISH);
       }
      //Do other things
      return txt;
   }

   public static void main(String[] args) {
       try {
           System.out.println("metaPhone(null) = \"" + new Main().metaPhone(null) + "\"");
       } catch (NullPointerException e) {
           System.out.println("NullPointerException");
       }
   }
}
