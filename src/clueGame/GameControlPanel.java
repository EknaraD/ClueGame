package clueGame;

import java.awt.Color;
import java.awt.GridLayout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EtchedBorder;
import javax.swing.border.TitledBorder;

public class GameControlPanel extends JPanel {

    private JTextField theTurn;
    private JTextField theRoll;
    private JTextField theGuess;
    private JTextField theGuessResult;

    private JButton accusation;
    private JButton next;

    public GameControlPanel() {

        setLayout(new GridLayout(2, 1));

        // TOP ROW
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new GridLayout(1, 4));

        // Whose turn?
        JPanel turnPanel = new JPanel();
        turnPanel.setLayout(new GridLayout(2, 1));

        JLabel turnLabel = new JLabel("Whose turn?");
        theTurn = new JTextField();
        theTurn.setEditable(false);

        turnPanel.add(turnLabel);
        turnPanel.add(theTurn);

        // Roll
        JPanel rollPanel = new JPanel();
        rollPanel.setLayout(new GridLayout(1, 2));

        JLabel rollLabel = new JLabel("Roll:");
        theRoll = new JTextField();
        theRoll.setEditable(false);

        rollPanel.add(rollLabel);
        rollPanel.add(theRoll);

        // Make Accusation button
        accusation = new JButton("Make Accusation");

        accusation.addActionListener(e -> {Board.getInstance().handleAccusationButton();});

        // NEXT button
        next = new JButton("NEXT!");

        next.addActionListener(e -> {Board.getInstance().nextTurn();});

        topPanel.add(turnPanel);
        topPanel.add(rollPanel);
        topPanel.add(accusation);
        topPanel.add(next);

        // BOTTOM ROW
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new GridLayout(1, 2));

        // Guess section
        JPanel guessPanel = new JPanel(new GridLayout(1, 1));
        guessPanel.setBorder(new TitledBorder(new EtchedBorder(), "Guess"));

        theGuess = new JTextField();
        theGuess.setEditable(false);

        guessPanel.add(theGuess);

        // Guess result section
        JPanel resultPanel = new JPanel(new GridLayout(1, 1));
        resultPanel.setBorder(new TitledBorder(new EtchedBorder(), "Guess Result"));

        theGuessResult = new JTextField();
        theGuessResult.setEditable(false);

        resultPanel.add(theGuessResult);

        bottomPanel.add(guessPanel);
        bottomPanel.add(resultPanel);

        add(topPanel);
        add(bottomPanel);
    }

    // Updates whose turn it is and the dice roll
    public void setTurn(Player player, int roll) {
        theTurn.setText(player.getName());
        theTurn.setBackground(player.getColor());
        theRoll.setText(Integer.toString(roll));
    }

    // Updates the guess
    public void setGuess(String guess) {
        if (guess == null) {
            theGuess.setText("");
        } else {
            theGuess.setText(guess);
        }
    }

    // Updates the guess result
    public void setGuessResult(String result) {
        if (result == null) {
            theGuessResult.setText("");
        } else {
            theGuessResult.setText(result);
        }
    }

    // Shows the guess with the suggesting player's color
    public void setGuess(String guess, Color color) {
        setGuess(guess);
        theGuess.setBackground(color == null ? Color.WHITE : color);
    }

    // Shows the result with the disproving player's color
    public void setGuessResult(String result, Color color) {
        setGuessResult(result);
        theGuessResult.setBackground(color == null ? Color.WHITE : color);
    }

    // Main to test the panel
    public static void main(String[] args) {

        GameControlPanel panel = new GameControlPanel();

        JFrame frame = new JFrame();
        frame.setContentPane(panel);
        frame.setSize(750, 180);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);

        panel.setTurn(new ComputerPlayer("Grace Loop", Color.BLUE, 0, 18), 5);

        panel.setGuess("I have no guess!");
        panel.setGuessResult("So you have nothing?");
    }
}