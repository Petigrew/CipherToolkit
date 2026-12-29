public class CipherFactory {

    public static Cipher create(String type, String key) {
        String t = type.toLowerCase().trim();
        String k = key.trim();

        if (t.equals("caesar")) {
            try {
                return new CaesarCipher(Integer.parseInt(k));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("The Caesar key must be a whole number, like 3.");
            }
        } else if (t.equals("substitution")) {
            return new SubstitutionCipher(k);
        } else if (t.equals("vigenere")) {
            return new VigenereCipher(k);
        } else {
            throw new IllegalArgumentException("Unknown cipher: " + type);
        }
    }
}
