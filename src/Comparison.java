public class Comparison {

    public static void compare(String message, Cipher[] ciphers) {
        System.out.println("==================================================");
        System.out.println("PLAINTEXT");
        System.out.println("==================================================");
        System.out.println(message);
        System.out.println("Top letters: " + Analyzer.topLetters(message, 5));
        System.out.println();

        for (Cipher cipher : ciphers) {
            String encrypted = cipher.encrypt(message);

            System.out.println("--------------------------------------------------");
            System.out.println(cipher.name());
            System.out.println("--------------------------------------------------");
            System.out.println(encrypted);
            System.out.println("Top letters: " + Analyzer.topLetters(encrypted, 5));
            System.out.println();
        }
    }
}