import java.math.BigInteger;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * The JSON answers behind the website. All real work is done by the Java cipher
 * and attack classes; this class only calls them and packs the results as JSON.
 */
public class WebApi {

    private static final int MAX_TEXT = 5000;
    private static final String[] KEYWORDS = {"LEMON", "CIPHER", "ORANGE", "VIOLET", "ENIGMA", "SECRET"};
    private static final Random RANDOM = new Random();

    // ------------------------------------------------------------------
    // /api/crypt : encrypt or decrypt one message
    // ------------------------------------------------------------------
    static String crypt(Map<String, String> p) {
        String text = checkText(p.get("text"), 0);
        Cipher cipher = CipherFactory.create(p.getOrDefault("cipher", ""), p.getOrDefault("key", ""));

        String result = p.getOrDefault("mode", "encrypt").equals("decrypt")
            ? cipher.decrypt(text)
            : cipher.encrypt(text);

        return "{\"result\":" + q(result) + ",\"cipher\":" + q(cipher.name()) + "}";
    }

    // ------------------------------------------------------------------
    // /api/compare : one message through all three ciphers, with letter counts
    // ------------------------------------------------------------------
    static String compare(Map<String, String> p) {
        String text = checkText(p.get("text"), 0);
        String shift = p.getOrDefault("shift", "3").trim();
        String keyword = p.getOrDefault("keyword", "").trim();
        String subKey = p.getOrDefault("subkey", "").trim();
        if (subKey.isEmpty()) {
            subKey = SubstitutionCipher.randomKey();
        }

        Cipher caesar = CipherFactory.create("caesar", shift);
        Cipher sub = CipherFactory.create("substitution", subKey);
        Cipher vigenere = CipherFactory.create("vigenere", keyword);

        return "{\"plain\":" + entry("plain", "Plaintext", "", text)
            + ",\"ciphers\":["
            + entry("caesar", caesar.name(), shift, caesar.encrypt(text)) + ","
            + entry("substitution", sub.name(), subKey.toUpperCase(), sub.encrypt(text)) + ","
            + entry("vigenere", vigenere.name(), keyword.toUpperCase(), vigenere.encrypt(text))
            + "]}";
    }

    private static String entry(String id, String name, String key, String text) {
        return "{\"id\":" + q(id)
            + ",\"name\":" + q(name)
            + ",\"key\":" + q(key)
            + ",\"text\":" + q(text)
            + ",\"counts\":" + ints(Analyzer.countLetters(text))
            + ",\"ic\":" + fmt(Attacks.indexOfCoincidence(text), 4)
            + "}";
    }

    // ------------------------------------------------------------------
    // /api/attack : encrypt with a secret key, then break it without the key
    // ------------------------------------------------------------------
    static String attack(Map<String, String> p) {
        String type = p.getOrDefault("cipher", "caesar").toLowerCase().trim();
        String key = p.getOrDefault("key", "").trim();
        String text = checkText(p.get("text"), 20);

        switch (type) {
            case "caesar":
                return attackCaesar(text, key);
            case "substitution":
                return attackSubstitution(text, key);
            case "vigenere":
                return attackVigenere(text, key);
            default:
                throw new IllegalArgumentException("Unknown cipher: " + type);
        }
    }

    private static String attackCaesar(String text, String key) {
        int secret;
        if (key.isEmpty()) {
            secret = 1 + RANDOM.nextInt(25);
        } else {
            try {
                secret = Math.floorMod(Integer.parseInt(key), 26);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("The Caesar key must be a whole number, like 11.");
            }
            if (secret == 0) {
                throw new IllegalArgumentException("A shift of 0 (or 26) leaves the message unchanged. Pick a number from 1 to 25.");
            }
        }
        String ciphertext = new CaesarCipher(secret).encrypt(text);

        long start = System.nanoTime();
        double[] scores = new double[26];
        int best = 0;
        for (int shift = 0; shift < 26; shift++) {
            scores[shift] = Attacks.chiSquared(new CaesarCipher(shift).decrypt(ciphertext));
            if (scores[shift] < scores[best]) {
                best = shift;
            }
        }
        String recovered = new CaesarCipher(best).decrypt(ciphertext);
        double ms = (System.nanoTime() - start) / 1e6;

        return "{\"cipher\":\"caesar\""
            + ",\"secret\":" + q(String.valueOf(secret))
            + ",\"found\":" + q(String.valueOf(best))
            + ",\"correct\":" + (best == secret)
            + ",\"ciphertext\":" + q(ciphertext)
            + ",\"recovered\":" + q(recovered)
            + ",\"scores\":" + decimals(scores, 1)
            + ",\"best\":" + best
            + ",\"keyspace\":\"26\""
            + ",\"ms\":" + fmt(ms, 3)
            + "}";
    }

    private static String attackSubstitution(String text, String key) {
        String secret = key.isEmpty() ? SubstitutionCipher.randomKey() : key.toUpperCase();
        Cipher cipher = new SubstitutionCipher(secret);          // validates the key
        String ciphertext = cipher.encrypt(text);

        long start = System.nanoTime();
        String guess = Attacks.frequencyAttackSubstitution(ciphertext);
        double ms = (System.nanoTime() - start) / 1e6;

        int right = 0;
        int total = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isLetter(c)) {
                total++;
                if (Character.toUpperCase(guess.charAt(i)) == Character.toUpperCase(c)) {
                    right++;
                }
            }
        }
        double accuracy = total == 0 ? 0 : 100.0 * right / total;

        // For each cipher letter: what the attacker guessed, and what it really stands for.
        StringBuilder guessMap = new StringBuilder();
        StringBuilder trueMap = new StringBuilder();
        for (char c = 'A'; c <= 'Z'; c++) {
            char g = '?';
            for (int i = 0; i < ciphertext.length(); i++) {
                if (Character.toUpperCase(ciphertext.charAt(i)) == c) {
                    g = Character.toUpperCase(guess.charAt(i));
                    break;
                }
            }
            guessMap.append(g);
            trueMap.append((char) ('A' + secret.indexOf(c)));
        }

        String warning = total < 150
            ? "Short message: frequency analysis needs a longer ciphertext to be reliable."
            : "";

        return "{\"cipher\":\"substitution\""
            + ",\"secret\":" + q(secret)
            + ",\"ciphertext\":" + q(ciphertext)
            + ",\"recovered\":" + q(guess)
            + ",\"original\":" + q(text)
            + ",\"accuracy\":" + fmt(accuracy, 1)
            + ",\"guessMap\":" + q(guessMap.toString())
            + ",\"trueMap\":" + q(trueMap.toString())
            + ",\"keyspace\":" + q(factorial(26).toString())
            + ",\"warning\":" + q(warning)
            + ",\"ms\":" + fmt(ms, 3)
            + "}";
    }

    private static String attackVigenere(String text, String key) {
        String secret = key.isEmpty() ? KEYWORDS[RANDOM.nextInt(KEYWORDS.length)] : key.toUpperCase();
        if (secret.length() > 30) {
            throw new IllegalArgumentException("Keep the keyword under 30 letters.");
        }
        Cipher cipher = new VigenereCipher(secret);              // validates the key
        String ciphertext = cipher.encrypt(text);

        long start = System.nanoTime();
        String letters = lettersOnly(ciphertext);
        int maxLen = Math.max(1, Math.min(20, letters.length() / 4));
        double[] averages = new double[maxLen];                  // averages[0] is key length 1
        double top = 0;

        for (int len = 1; len <= maxLen; len++) {
            double total = 0;
            for (int s = 0; s < len; s++) {
                total += Attacks.indexOfCoincidence(columnOf(letters, len, s));
            }
            averages[len - 1] = total / len;
            top = Math.max(top, averages[len - 1]);
        }

        // Multiples of the true length score high too, so take the smallest length near the top.
        int length = 1;
        for (int len = 1; len <= maxLen; len++) {
            if (averages[len - 1] >= top * 0.9) {
                length = len;
                break;
            }
        }

        String found = Attacks.crackVigenereKey(ciphertext, length);
        String recovered = new VigenereCipher(found).decrypt(ciphertext);
        double ms = (System.nanoTime() - start) / 1e6;

        String warning = letters.length() < 100
            ? "Short message: this attack needs more ciphertext to be reliable."
            : "";

        return "{\"cipher\":\"vigenere\""
            + ",\"secret\":" + q(secret)
            + ",\"found\":" + q(found)
            + ",\"correct\":" + found.equals(secret)
            + ",\"length\":" + length
            + ",\"lengthCorrect\":" + (length == secret.length())
            + ",\"ciphertext\":" + q(ciphertext)
            + ",\"recovered\":" + q(recovered)
            + ",\"ics\":" + decimals(averages, 4)
            + ",\"icPlain\":" + fmt(Attacks.indexOfCoincidence(text), 4)
            + ",\"icCipher\":" + fmt(Attacks.indexOfCoincidence(ciphertext), 4)
            + ",\"keyspace\":" + q(BigInteger.valueOf(26).pow(secret.length()).toString())
            + ",\"warning\":" + q(warning)
            + ",\"ms\":" + fmt(ms, 3)
            + "}";
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /** Rejects empty, huge or non-English text so the classical ciphers never see input they cannot handle. */
    static String checkText(String text, int minLetters) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("The message is empty. Type something first.");
        }
        if (text.length() > MAX_TEXT) {
            throw new IllegalArgumentException("The message is too long (limit: " + MAX_TEXT + " characters).");
        }
        int letters = 0;
        for (char c : text.toCharArray()) {
            if (Character.isLetter(c)) {
                if (c > 127) {
                    throw new IllegalArgumentException("Use English letters A-Z only. Accented and non-Latin letters are not supported by these ciphers.");
                }
                letters++;
            }
        }
        if (letters < minLetters) {
            throw new IllegalArgumentException("Use a longer message: the attack needs at least " + minLetters + " letters.");
        }
        return text;
    }

    private static String lettersOnly(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (Character.isLetter(c)) {
                sb.append(Character.toUpperCase(c));
            }
        }
        return sb.toString();
    }

    private static String columnOf(String letters, int step, int start) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < letters.length(); i += step) {
            sb.append(letters.charAt(i));
        }
        return sb.toString();
    }

    private static BigInteger factorial(int n) {
        BigInteger result = BigInteger.ONE;
        for (int i = 2; i <= n; i++) {
            result = result.multiply(BigInteger.valueOf(i));
        }
        return result;
    }

    private static String q(String s) {
        return WebServer.quote(s);
    }

    private static String fmt(double value, int digits) {
        return String.format(Locale.ROOT, "%." + digits + "f", value);
    }

    private static String ints(int[] values) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(values[i]);
        }
        return sb.append(']').toString();
    }

    private static String decimals(double[] values, int digits) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(fmt(values[i], digits));
        }
        return sb.append(']').toString();
    }
}
