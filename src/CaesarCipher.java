public class CaesarCipher implements Cipher {

    private final int shift;

    public CaesarCipher(int shift) {
        this.shift = ((shift % 26) + 26) % 26;
    }

    private String rotate(String text, int k) {
        StringBuilder result = new StringBuilder();

        for (char c : text.toCharArray()) {
            if (Character.isUpperCase(c)) {
                result.append((char) ('A' + (c - 'A' + k) % 26));
            } else if (Character.isLowerCase(c)) {
                result.append((char) ('a' + (c - 'a' + k) % 26));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    @Override
    public String encrypt(String plaintext) {
        return rotate(plaintext, shift);
    }

    @Override
    public String decrypt(String ciphertext) {
        return rotate(ciphertext, 26 - shift);
    }

    @Override
    public String name() {
        return "Caesar (shift=" + shift + ")";
    }
}