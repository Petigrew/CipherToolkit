import javax.swing.*;
import java.awt.*;

public class ToolkitGUI extends JFrame {

    public ToolkitGUI() {
        super("Classical Cipher Learning Toolkit");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 650);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("1. Encrypt / Decrypt", buildEncryptTab());
        // More tabs will be added here in later stages.

        add(tabs);
    }

    // Builds a Cipher object from the dropdown choice and the typed key.
    // Throws IllegalArgumentException with a friendly message if the key is bad.
    static Cipher makeCipher(String type, String key) {
        if (type.equals("Caesar")) {
            try {
                return new CaesarCipher(Integer.parseInt(key.trim()));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("The Caesar key must be a whole number, like 3.");
            }
        } else if (type.equals("Substitution")) {
            return new SubstitutionCipher(key.trim());
        } else {
            return new VigenereCipher(key.trim());
        }
    }

    // ---------------- TAB 1: Encrypt / Decrypt ----------------

    private JPanel buildEncryptTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // ----- top area: cipher choice, key, hint -----
        JComboBox<String> cipherBox =
            new JComboBox<>(new String[] {"Caesar", "Substitution", "Vigenere"});
        JTextField keyField = new JTextField(28);
        JButton randomKeyButton = new JButton("Random key");
        JLabel hint = new JLabel(" ");

        JPanel keyRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        keyRow.add(new JLabel("Cipher:"));
        keyRow.add(cipherBox);
        keyRow.add(new JLabel("Key:"));
        keyRow.add(keyField);
        keyRow.add(randomKeyButton);

        JPanel north = new JPanel(new GridLayout(2, 1));
        north.add(keyRow);
        north.add(hint);
        panel.add(north, BorderLayout.NORTH);

        // ----- middle area: input and output boxes -----
        JTextArea inputArea = new JTextArea("Hello, World!");
        JTextArea outputArea = new JTextArea();
        outputArea.setEditable(false);

        for (JTextArea area : new JTextArea[] {inputArea, outputArea}) {
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
        }

        JScrollPane inputScroll = new JScrollPane(inputArea);
        inputScroll.setBorder(BorderFactory.createTitledBorder("Input text"));
        JScrollPane outputScroll = new JScrollPane(outputArea);
        outputScroll.setBorder(BorderFactory.createTitledBorder("Result"));

        JPanel middle = new JPanel(new GridLayout(2, 1, 0, 10));
        middle.add(inputScroll);
        middle.add(outputScroll);
        panel.add(middle, BorderLayout.CENTER);

        // ----- bottom area: buttons -----
        JButton encryptButton = new JButton("Encrypt");
        JButton decryptButton = new JButton("Decrypt");
        JButton moveButton = new JButton("Move result to input");
        JButton clearButton = new JButton("Clear");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        buttons.add(encryptButton);
        buttons.add(decryptButton);
        buttons.add(moveButton);
        buttons.add(clearButton);
        panel.add(buttons, BorderLayout.SOUTH);

        // ----- behaviour -----
        // When the dropdown changes, update the hint and put in a sample key.
        Runnable refresh = () -> {
            String type = (String) cipherBox.getSelectedItem();
            if (type.equals("Caesar")) {
                hint.setText("Key: a whole number, for example 3");
                keyField.setText("3");
                randomKeyButton.setEnabled(false);
            } else if (type.equals("Substitution")) {
                hint.setText("Key: 26 different letters, A to Z in a scrambled order");
                keyField.setText("QWERTYUIOPASDFGHJKLZXCVBNM");
                randomKeyButton.setEnabled(true);
            } else {
                hint.setText("Key: a word made of letters only, for example LEMON");
                keyField.setText("LEMON");
                randomKeyButton.setEnabled(false);
            }
        };
        cipherBox.addActionListener(e -> refresh.run());
        refresh.run();

        randomKeyButton.addActionListener(e -> keyField.setText(SubstitutionCipher.randomKey()));

        encryptButton.addActionListener(e ->
            process((String) cipherBox.getSelectedItem(), keyField.getText(),
                    inputArea.getText(), outputArea, true));

        decryptButton.addActionListener(e ->
            process((String) cipherBox.getSelectedItem(), keyField.getText(),
                    inputArea.getText(), outputArea, false));

        moveButton.addActionListener(e -> {
            inputArea.setText(outputArea.getText());
            outputArea.setText("");
        });

        clearButton.addActionListener(e -> {
            inputArea.setText("");
            outputArea.setText("");
        });

        return panel;
    }

    // Runs the chosen cipher and shows the result, or a popup if the key is bad.
    private void process(String type, String key, String text, JTextArea out, boolean encrypt) {
        try {
            Cipher cipher = makeCipher(type, key);
            out.setText(encrypt ? cipher.encrypt(text) : cipher.decrypt(text));
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Check your key", JOptionPane.WARNING_MESSAGE);
        }
    }

    // ---------------- Program entry point ----------------

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // If this fails, Swing just uses its default look.
        }
        SwingUtilities.invokeLater(() -> new ToolkitGUI().setVisible(true));
    }
}