import java.util.Random;
import java.util.Scanner;

public class Main {

    private static final Scanner in = new Scanner(System.in);

    // A long built-in text, because attacks need enough letters to work.
    private static final String SAMPLE =
        "Classical ciphers were used for centuries to protect secret messages. "
      + "Julius Caesar shifted letters to hide his military orders, and later "
      + "people invented more complicated systems. However, every one of these "
      + "methods leaves patterns in the text, and a patient analyst can use "
      + "those patterns to recover the original message without ever "
      + "knowing the key. During the sixteenth century, a French diplomat "
      + "described a cipher that uses a keyword to change the shift for every "
      + "letter. For almost three hundred years, many people believed that this "
      + "system could never be broken. Then a retired army officer noticed that "
      + "repeating keywords create repeating patterns, and he found a way to "
      + "measure the length of the key. Once the length is known, the problem "
      + "turns into several simple Caesar ciphers, and each of them can be "
      + "solved by counting letters. Modern encryption was designed to avoid "
      + "exactly these weaknesses, which is why computers today rely on "
      + "mathematics instead of simple letter substitutions.";

    public static void main(String[] args) {
        boolean running = true;

        while (running) {
            printMenu();
            String choice = in.nextLine().trim();

            switch (choice) {
                case "1":
                    encryptOrDecrypt(true);
                    break;
                case "2":
                    encryptOrDecrypt(false);
                    break;
                case "3":
                    compareMode();
                    break;
                case "4":
                    attackMode();
                    break;
                case "5":
                    running = false;
                    System.out.println("Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice. Please type 1, 2, 3, 4 or 5.");
            }
        }
    }

    // ---------- Menu and input helpers ----------

    private static void printMenu() {
        System.out.println();
        System.out.println("=== CLASSICAL CIPHER LEARNING TOOLKIT ===");
        System.out.println("1. Encrypt a message");
        System.out.println("2. Decrypt a message");
        System.out.println("3. Compare all three ciphers");
        System.out.println("4. Break a cipher (attack demo)");
        System.out.println("5. Exit");
        System.out.print("Choose an option: ");
    }

    private static String ask(String prompt) {
        System.out.print(prompt);
        return in.nextLine();
    }

    // Asks which cipher and its key. Returns null if something went wrong.
    private static Cipher chooseCipher() {
        System.out.println("1. Caesar   2. Substitution   3. Vigenere");
        String choice = ask("Choose a cipher: ").trim();

        try {
            if (choice.equals("1")) {
                int shift = Integer.parseInt(ask("Shift (a whole number): ").trim());
                return new CaesarCipher(shift);

            } else if (choice.equals("2")) {
                String key = ask("26-letter key (press Enter for a random one): ").trim();
                if (key.isEmpty()) {
                    key = SubstitutionCipher.randomKey();
                    System.out.println("Random key: " + key + "  (save it to decrypt later!)");
                }
                return new SubstitutionCipher(key);

            } else if (choice.equals("3")) {
                String key = ask("Keyword (letters only): ").trim();
                return new VigenereCipher(key);

            } else {
                System.out.println("Invalid cipher choice.");
            }
        } catch (NumberFormatException e) {
            System.out.println("That is not a whole number.");
        } catch (IllegalArgumentException e) {
            System.out.println("Problem with the key: " + e.getMessage());
        }
        return null;
    }

    // ---------- Option 1 and 2 ----------

    private static void encryptOrDecrypt(boolean encrypt) {
        Cipher cipher = chooseCipher();
        if (cipher == null) {
            return;
        }

        String text = ask("Enter the text: ");
        String result = encrypt ? cipher.encrypt(text) : cipher.decrypt(text);

        System.out.println();
        System.out.println(cipher.name());
        System.out.println("Result: " + result);
    }

    // ---------- Option 3 ----------

    private static void compareMode() {
        String message = ask("Enter a message (or press Enter for the sample): ");
        if (message.trim().isEmpty()) {
            message = SAMPLE;
        }

        try {
            int shift = Integer.parseInt(ask("Caesar shift: ").trim());
            String keyword = ask("Vigenere keyword: ").trim();

            Cipher[] ciphers = {
                new CaesarCipher(shift),
                new SubstitutionCipher(SubstitutionCipher.randomKey()),
                new VigenereCipher(keyword)
            };
            Comparison.compare(message, ciphers);

        } catch (NumberFormatException e) {
            System.out.println("That is not a whole number.");
        } catch (IllegalArgumentException e) {
            System.out.println("Problem with the key: " + e.getMessage());
        }
    }

    // ---------- Option 4 ----------

    private static void attackMode() {
        String message = ask("Enter a LONG message (or press Enter for the sample): ");
        if (message.trim().isEmpty()) {
            message = SAMPLE;
        }

        System.out.println("1. Caesar   2. Substitution   3. Vigenere");
        String choice = ask("Which cipher should we break? ").trim();

        if (choice.equals("1")) {
            attackCaesar(message);
        } else if (choice.equals("2")) {
            attackSubstitution(message);
        } else if (choice.equals("3")) {
            attackVigenere(message);
        } else {
            System.out.println("Invalid choice.");
        }
    }

    private static void attackCaesar(String message) {
        int secret = new Random().nextInt(25) + 1;     // 1 to 25
        String ciphertext = new CaesarCipher(secret).encrypt(message);

        System.out.println();
        System.out.println("Ciphertext: " + ciphertext);
        System.out.println();
        System.out.println("Attacker tries all 26 shifts:");

        int found = Attacks.bruteForceCaesar(ciphertext);

        System.out.println();
        System.out.println("Best guess for the key: " + found);
        System.out.println("Real secret key was   : " + secret);
        System.out.println("Recovered text: " + new CaesarCipher(found).decrypt(ciphertext));
    }

    private static void attackSubstitution(String message) {
        String secretKey = SubstitutionCipher.randomKey();
        String ciphertext = new SubstitutionCipher(secretKey).encrypt(message);

        System.out.println();
        System.out.println("Ciphertext:");
        System.out.println(ciphertext);
        System.out.println();
        System.out.println("Attacker's guess (the key was never used):");
        System.out.println(Attacks.frequencyAttackSubstitution(ciphertext));
        System.out.println();
        System.out.println("Original message:");
        System.out.println(message);
        System.out.println();
        System.out.println("Possible keys: about 400,000,000,000,000,000,000,000,000");
        System.out.println("Still mostly broken by simply counting letters.");
    }

    private static void attackVigenere(String message) {
        String keyword = ask("Choose a secret keyword (letters only): ").trim();

        try {
            String ciphertext = new VigenereCipher(keyword).encrypt(message);

            System.out.println();
            System.out.println("Ciphertext: " + ciphertext);
            System.out.println();
            System.out.printf("IC of plaintext  : %.4f%n", Attacks.indexOfCoincidence(message));
            System.out.printf("IC of ciphertext : %.4f%n", Attacks.indexOfCoincidence(ciphertext));
            System.out.println();

            System.out.println("Step 1: finding the key length");
            int length = Attacks.guessKeyLength(ciphertext, 20);
            System.out.println("Best guess for key length: " + length);

            System.out.println();
            System.out.println("Step 2: cracking each column");
            String foundKey = Attacks.crackVigenereKey(ciphertext, length);
            System.out.println("Recovered key: " + foundKey);
            System.out.println("Real key was : " + keyword.toUpperCase());

            System.out.println();
            System.out.println("Step 3: decrypting");
            System.out.println(new VigenereCipher(foundKey).decrypt(ciphertext));

        } catch (IllegalArgumentException e) {
            System.out.println("Problem with the keyword: " + e.getMessage());
        }
    }
}