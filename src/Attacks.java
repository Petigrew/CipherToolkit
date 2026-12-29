import java.util.Arrays;

public class Attacks {

    // Typical English letter frequencies in percent, A to Z.
    private static final double[] ENGLISH = {
        8.2, 1.5, 2.8, 4.3, 12.7, 2.2, 2.0, 6.1, 7.0, 0.15,
        0.77, 4.0, 2.4, 6.7, 7.5, 1.9, 0.095, 6.0, 6.3, 9.1,
        2.8, 0.98, 2.4, 0.15, 2.0, 0.074
    };

    // English letters from most common to least common.
    private static final String ENGLISH_ORDER = "ETAOINSHRDLCUMWFGYPBVKJXQZ";

    // Lower score = the text looks more like English.
    public static double chiSquared(String text) {
        int[] counts = Analyzer.countLetters(text);
        int total = Analyzer.totalLetters(text);

        if (total == 0) {
            return Double.MAX_VALUE;
        }

        double score = 0;
        for (int i = 0; i < 26; i++) {
            double expected = total * ENGLISH[i] / 100.0;
            double difference = counts[i] - expected;
            score += difference * difference / expected;
        }
        return score;
    }

    // ATTACK 1: try all 26 shifts, return the one that looks most like English.
    public static int bruteForceCaesar(String ciphertext) {
        int bestShift = 0;
        double bestScore = Double.MAX_VALUE;

        for (int shift = 0; shift < 26; shift++) {
            String attempt = new CaesarCipher(shift).decrypt(ciphertext);
            double score = chiSquared(attempt);

            String preview = attempt.length() > 45 ? attempt.substring(0, 45) : attempt;
            System.out.printf("Shift %2d  score %8.1f  %s%n", shift, score, preview);

            if (score < bestScore) {
                bestScore = score;
                bestShift = shift;
            }
        }
        return bestShift;
    }

    // ATTACK 2: match cipher letters to English letters by frequency rank.
    public static String frequencyAttackSubstitution(String ciphertext) {
        int[] counts = Analyzer.countLetters(ciphertext);

        // Sort the 26 letter positions so the most frequent comes first.
        Integer[] order = new Integer[26];
        for (int i = 0; i < 26; i++) {
            order[i] = i;
        }
        Arrays.sort(order, (a, b) -> counts[b] - counts[a]);

        // Most frequent cipher letter -> E, second -> T, and so on.
        char[] guess = new char[26];
        for (int rank = 0; rank < 26; rank++) {
            guess[order[rank]] = ENGLISH_ORDER.charAt(rank);
        }

        StringBuilder result = new StringBuilder();
        for (char c : ciphertext.toCharArray()) {
            if (Character.isUpperCase(c)) {
                result.append(guess[c - 'A']);
            } else if (Character.isLowerCase(c)) {
                result.append(Character.toLowerCase(guess[c - 'a']));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
        // Keeps only the letters of a text, in uppercase.
    private static String lettersOnly(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (Character.isLetter(c)) {
                sb.append(Character.toUpperCase(c));
            }
        }
        return sb.toString();
    }

    // Takes every "step"-th letter starting at position "start".
    private static String column(String letters, int step, int start) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < letters.length(); i += step) {
            sb.append(letters.charAt(i));
        }
        return sb.toString();
    }

    // Index of Coincidence: chance that two random letters are equal.
    public static double indexOfCoincidence(String text) {
        int[] counts = Analyzer.countLetters(text);
        int n = Analyzer.totalLetters(text);

        if (n < 2) {
            return 0;
        }

        double sum = 0;
        for (int c : counts) {
            sum += c * (c - 1.0);
        }
        return sum / (n * (n - 1.0));
    }

    // ATTACK 3a: guess the Vigenere key length using the IC.
    public static int guessKeyLength(String ciphertext, int maxLength) {
        String letters = lettersOnly(ciphertext);
        double[] averages = new double[maxLength + 1];
        double best = 0;

        for (int length = 1; length <= maxLength; length++) {
            double total = 0;
            for (int start = 0; start < length; start++) {
                total += indexOfCoincidence(column(letters, length, start));
            }
            averages[length] = total / length;
            System.out.printf("Length %2d  average IC %.4f%n", length, averages[length]);

            if (averages[length] > best) {
                best = averages[length];
            }
        }

        // Multiples of the true length also score high, so choose the
        // SMALLEST length that is close to the best score.
        for (int length = 1; length <= maxLength; length++) {
            if (averages[length] >= best * 0.9) {
                return length;
            }
        }
        return 1;
    }

    // ATTACK 3b: given the key length, crack each column as a Caesar cipher.
    public static String crackVigenereKey(String ciphertext, int keyLength) {
        String letters = lettersOnly(ciphertext);
        StringBuilder key = new StringBuilder();

        for (int start = 0; start < keyLength; start++) {
            String col = column(letters, keyLength, start);

            int bestShift = 0;
            double bestScore = Double.MAX_VALUE;

            for (int shift = 0; shift < 26; shift++) {
                String attempt = new CaesarCipher(shift).decrypt(col);
                double score = chiSquared(attempt);
                if (score < bestScore) {
                    bestScore = score;
                    bestShift = shift;
                }
            }
            key.append((char) ('A' + bestShift));
        }
        return key.toString();
    }
}