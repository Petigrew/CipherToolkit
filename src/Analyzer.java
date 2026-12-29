public class Analyzer {

    // Counts how many times each letter A-Z appears.
    // counts[0] is A, counts[1] is B, ... counts[25] is Z.
    public static int[] countLetters(String text) {
        int[] counts = new int[26];

        for (char c : text.toCharArray()) {
            char upper = Character.toUpperCase(c);
            if (upper >= 'A' && upper <= 'Z') {
                counts[upper - 'A']++;
            }
        }
        return counts;
    }

    // Total number of letters in the text (ignores spaces and punctuation).
    public static int totalLetters(String text) {
        int total = 0;
        for (int n : countLetters(text)) {
            total += n;
        }
        return total;
    }

    // Returns the n most frequent letters as text, e.g. "E=12.1%  T=9.0%"
    public static String topLetters(String text, int n) {
        int[] counts = countLetters(text);
        int total = totalLetters(text);
        boolean[] used = new boolean[26];
        StringBuilder sb = new StringBuilder();

        for (int rank = 0; rank < n; rank++) {
            int best = -1;
            for (int i = 0; i < 26; i++) {
                if (!used[i] && (best == -1 || counts[i] > counts[best])) {
                    best = i;
                }
            }
            if (counts[best] == 0) {
                break;
            }
            used[best] = true;
            double percent = 100.0 * counts[best] / total;
            sb.append(String.format("%c=%.1f%%  ", (char) ('A' + best), percent));
        }
        return sb.toString();
    }
}