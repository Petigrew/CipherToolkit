public class VigenereCipher implements Cipher {

    private final String key;

    public VigenereCipher(String key) {
        String k = key.toUpperCase();

        if (k.isEmpty()) {
            throw new IllegalArgumentException("Key must not be empty.");
        }
        for (char c : k.toCharArray()) {
            if (c < 'A' || c > 'Z') {
                throw new IllegalArgumentException("Key must contain only letters A-Z.");
            }
        }
        this.key = k;
    }

    private String process(String text, boolean encrypt) {
        StringBuilder result = new StringBuilder();
        int keyIndex = 0;

        for (char c : text.toCharArray()) {
            boolean upper = (c >= 'A' && c <= 'Z');
            boolean lower = (c >= 'a' && c <= 'z');

            if (upper || lower) {
                int shift = key.charAt(keyIndex % key.length()) - 'A';
                if (!encrypt) {
                    shift = 26 - shift;
                }

                char base = upper ? 'A' : 'a';
                result.append((char) (base + (c - base + shift) % 26));

                keyIndex++;
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

       @Override
    public String encrypt(String plaintext) {
        return process(plaintext, true);
    }

    @Override
    public String decrypt(String ciphertext) {
        return process(ciphertext, false);
    }

    @Override
    public String name() {
        return "Vigenere (key=" + key + ")";
    }
}