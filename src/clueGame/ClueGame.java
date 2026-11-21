package clueGame;

import java.awt.BorderLayout;

import javax.swing.JFrame;

/**
 * Main window for the Clue game. Holds the board in the center,
 * the game control panel on the bottom, and the known cards panel on the right.
 */
public class ClueGame extends JFrame {

    public ClueGame(Board board) {
        setTitle("Clue Game");
        setSize(900, 900);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // find the human player for the known cards panel
        Player human = null;
        for (Player player : board.getPlayers()) {
            if (player instanceof HumanPlayer) {
                human = player;
                break;
            }
        }

        GameControlPanel controlPanel = new GameControlPanel();
        KnownCardsPanel cardsPanel = new KnownCardsPanel(human, board.getPlayers());

        add(board, BorderLayout.CENTER);
        add(controlPanel, BorderLayout.SOUTH);
        add(cardsPanel, BorderLayout.EAST);
    }

    public static void main(String[] args) {
        Board board = Board.getInstance();
        board.setConfigFiles("ClueLayout.csv", "ClueSetup.txt");
        board.initialize();

        ClueGame game = new ClueGame(board);
        game.setLocationRelativeTo(null);
        game.setVisible(true);
    }
}