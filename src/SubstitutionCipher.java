import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SubstitutionCipher implements Cipher {

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final String key;

    public SubstitutionCipher(String key) {
        String k = key.toUpperCase();

        if (k.length() != 26) {
            throw new IllegalArgumentException("Key must have exactly 26 letters.");
        }
        Set<Character> seen = new HashSet<>();
        for (char c : k.toCharArray()) {
            if (c < 'A' || c > 'Z') {
                throw new IllegalArgumentException("Key must contain only letters.");
            }
            if (!seen.add(c)) {
                throw new IllegalArgumentException("Key must not repeat letters.");
            }
        }
        this.key = k;
    }

    public static String randomKey() {
        List<Character> letters = new ArrayList<>();
        for (char c = 'A'; c <= 'Z'; c++) {
            letters.add(c);
        }
        Collections.shuffle(letters);

        StringBuilder sb = new StringBuilder();
        for (char c : letters) {
            sb.append(c);
        }
        return sb.toString();
    }

    private String translate(String text, String from, String to) {
        StringBuilder result = new StringBuilder();

        for (char c : text.toCharArray()) {
            if (Character.isUpperCase(c)) {
                int index = from.indexOf(c);
                result.append(to.charAt(index));
            } else if (Character.isLowerCase(c)) {
                int index = from.indexOf(Character.toUpperCase(c));
                result.append(Character.toLowerCase(to.charAt(index)));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    @Override
    public String encrypt(String plaintext) {
        return translate(plaintext, ALPHABET, key);
    }

    @Override
    public String decrypt(String ciphertext) {
        return translate(ciphertext, key, ALPHABET);
    }

    @Override
    public String name() {
        return "Substitution (key=" + key + ")";
    }
}