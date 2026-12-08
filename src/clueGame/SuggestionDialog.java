package clueGame;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class SuggestionDialog extends JDialog {

    private JComboBox<Card> roomCombo;
    private JComboBox<Card> personCombo;
    private JComboBox<Card> weaponCombo;

    private Solution solution;

    public SuggestionDialog(String title, Room room, List<Card> deck) {
        super((java.awt.Frame) null, title, true);

        setLayout(new BorderLayout(10, 10));

        JPanel fields = new JPanel(new GridLayout(3, 2, 5, 5));

        // Room
        fields.add(new JLabel("Room"));

        if (room == null) {
            // Accusation: allow the user to choose a room
            roomCombo = new JComboBox<>();
            addCards(roomCombo, deck, CardType.ROOM);
            fields.add(roomCombo);
        } else {
            // Suggestion: room is determined by current location
            JTextField roomField = new JTextField(room.getName());
            roomField.setEditable(false);
            fields.add(roomField);
        }

        // Person
        fields.add(new JLabel("Person"));
        personCombo = new JComboBox<>();
        addCards(personCombo, deck, CardType.PERSON);
        fields.add(personCombo);

        // Weapon
        fields.add(new JLabel("Weapon"));
        weaponCombo = new JComboBox<>();
        addCards(weaponCombo, deck, CardType.WEAPON);
        fields.add(weaponCombo);

        add(fields, BorderLayout.CENTER);

        // Buttons
        JPanel buttons = new JPanel(new FlowLayout());

        JButton submit = new JButton("Submit");
        JButton cancel = new JButton("Cancel");

        submit.addActionListener(e -> {
            Card selectedRoom;

            if (room == null) {
                selectedRoom = (Card) roomCombo.getSelectedItem();
            } else {
                selectedRoom = findCard(deck, room.getName(), CardType.ROOM);
            }

            Card selectedPerson = (Card) personCombo.getSelectedItem();
            Card selectedWeapon = (Card) weaponCombo.getSelectedItem();

            if (selectedRoom != null
                    && selectedPerson != null
                    && selectedWeapon != null) {

                solution = new Solution(
                        selectedRoom,
                        selectedPerson,
                        selectedWeapon
                );

                dispose();
            }
        });

        cancel.addActionListener(e -> {
            solution = null;
            dispose();
        });

        buttons.add(submit);
        buttons.add(cancel);

        add(buttons, BorderLayout.SOUTH);

        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        getRootPane().setDefaultButton(submit);

        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    // Adds only cards of the requested type to a combo box
    private void addCards(JComboBox<Card> combo, List<Card> deck, CardType type) {
        for (Card card : deck) {
            if (card.getCardType() == type) {
                combo.addItem(card);
            }
        }

        // Display card names instead of Java object references
        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list,
                    Object value,
                    int index,
                    boolean isSelected,
                    boolean cellHasFocus) {

                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

                if (value instanceof Card) {
                    setText(((Card) value).getCardName());
                }

                return this;
            }
        });
    }

    // Finds a card by its name and type
    private Card findCard(List<Card> deck, String name, CardType type) {
        for (Card card : deck) {
            if (card.getCardName().equals(name) && card.getCardType() == type) {
                return card;
            }
        }

        return null;
    }

    // Returns the completed solution, or null if Cancel was pressed
    public Solution getSolution() {
        return solution;
    }
}
