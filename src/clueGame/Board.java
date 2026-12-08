package clueGame;

import java.io.File;
import java.io.FileNotFoundException;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;
import javax.swing.JOptionPane;

import javax.swing.JPanel;

public class Board extends JPanel{
    private static Board theInstance = new Board();
    private BoardCell[][] board;
    private int numRows;
    private int numColumns;

    private String layoutConfigFile;
    private String setupConfigFile;

    private Map<Character, Room> roomMap;
    private Set<BoardCell> targets;
    private ArrayList<Player> players;
    private ArrayList<Card> deck;

    private Solution theAnswer;


    private static final boolean DEBUG_FIXED_SEED = false;
    private Random random = DEBUG_FIXED_SEED ? new Random(306) : new Random();
    private int currentPlayerIndex = -1;
    private int currentRoll;
    private boolean humanFinished = true;
    private BoardPanel boardPanel;
    private GameControlPanel controlPanel;

    private KnownCardsPanel knownCardsPanel;

    // the player who disproved the most recent suggestion (null if no one could)
    private Player lastDisprover;
    // true from the start of the human's turn until they move (accusations allowed then)
    private boolean humanCanAccuse = false;

    // set once someone makes an accusation; stops all further play
    private boolean gameOver = false;


    private Board() {
        roomMap = new HashMap<>();
        targets = new HashSet<>();
        players = new ArrayList<>();
        deck = new ArrayList<>();
    }

    public static Board getInstance() {return theInstance;}
    public BoardCell getCell(int row, int col) { return board[row][col];}
    public int getNumRows() {return numRows;}
    public int getNumColumns() {return numColumns;}
    public Room getRoom(char initial) {return roomMap.get(initial);}
    public Room getRoom(BoardCell cell) {return roomMap.get(cell.getInitial());}
    public Map<Character, Room> getRoomMap() {return roomMap;}
    public Set<BoardCell> getTargets() {return targets;}
    public ArrayList<Player> getPlayers() {return players;}
    public ArrayList<Card> getDeck() {return deck;}
    public Solution getSolution() {return theAnswer;}
    // lets tests use a known answer instead of the random one from deal()
    public void setSolution(Solution solution) {this.theAnswer = solution;}
    // lets tests use a small set of players with known hands
    public void setPlayers(ArrayList<Player> players) {this.players = players;}
    public Player getCurrentPlayer() {return currentPlayerIndex < 0 ? null : players.get(currentPlayerIndex);}

    public void setConfigFiles(String layout, String setup) {
        layoutConfigFile = layout;
        setupConfigFile = setup;
    }

    public void initialize() {
        try {
            roomMap.clear();
            targets.clear();
            players.clear();
            deck.clear();

            // reset game flow state (Board is a singleton, so it outlives one game)
            currentPlayerIndex = -1;
            humanFinished = true;
            humanCanAccuse = false;
            gameOver = false;

            loadSetupConfig();
            loadLayoutConfig();
            deal();

        } catch (BadConfigFormatException | FileNotFoundException e) {
            e.printStackTrace();
        }
    }

    private File findFile(String filename) {
        File file = new File(filename);

        if (file.exists()) {
            return file;
        }

        return new File("data", filename);
    }

    /**
     * Reads the setup file. Each line is a Room, Space, Player, or Weapon.
     * Rooms and spaces go in roomMap, players go in players, and every
     * Room, Player, and Weapon line also adds a card to the deck.
     */
    public void loadSetupConfig() throws BadConfigFormatException, FileNotFoundException {
        roomMap.clear();
        players.clear();
        deck.clear();

        Scanner scanner = new Scanner(findFile(setupConfigFile));
       
        try {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();

                // skip blank lines and comments
                if (line.isEmpty() || line.startsWith("//")) {
                    continue;
                }

                String[] parts = line.split(",");
                String type = parts[0].trim();

                // use equalsIgnoreCase, not ==, to compare Strings
                if (type.equalsIgnoreCase("Room") || type.equalsIgnoreCase("Space")) {
                    loadRoomLine(parts, line, type.equalsIgnoreCase("Room"));
                } else if (type.equalsIgnoreCase("Player")) {
                    loadPlayerLine(parts, line);
                } else if (type.equalsIgnoreCase("Weapon")) {
                    loadWeaponLine(parts, line);
                } else {
                    throw new BadConfigFormatException("Invalid setup type: " + type);
                }
            }
        } finally {
            // runs whether or not an exception was thrown, so the file always closes
            scanner.close();
        }

        if (roomMap.isEmpty()) {
            throw new BadConfigFormatException("setup file contains no rooms or spaces");
        }
    }


    // Room/Space line format: Room, name, initial
    private void loadRoomLine(String[] parts, String line, boolean isRoom) throws BadConfigFormatException {
        if (parts.length != 3) {
            throw new BadConfigFormatException("Invalid setup line: " + line);
        }

        String name = parts[1].trim();
        String initialText = parts[2].trim();

        if (initialText.length() != 1 || name.isEmpty()) {
            throw new BadConfigFormatException("Invalid setup line: " + line);
        }

        char initial = initialText.charAt(0);

        if (roomMap.containsKey(initial)) {
            throw new BadConfigFormatException("Duplicate room or space initial: " + initial);
        }

        roomMap.put(initial, new Room(name));

        // only real rooms are cards; Walkway and Unused are not
        if (isRoom) {
            deck.add(new Card(name, CardType.ROOM));
        }
    }

    // Player line format: Player, name, color, Human/Computer, start row, start col
    private void loadPlayerLine(String[] parts, String line) throws BadConfigFormatException {
        if (parts.length != 6) {
            throw new BadConfigFormatException("Invalid setup line: " + line);
        }

        String name = parts[1].trim();
        Color color = convertColor(parts[2]);
        String humanOrComputer = parts[3].trim();
        int row;
        int col;

        try {
            row = Integer.parseInt(parts[4].trim());
            col = Integer.parseInt(parts[5].trim());
        } catch (NumberFormatException e) {
            throw new BadConfigFormatException("Bad start location: " + line);
        }

        if (name.isEmpty()) {
            throw new BadConfigFormatException("Player has no name: " + line);
        }

        if (humanOrComputer.equalsIgnoreCase("Human")) {
            players.add(new HumanPlayer(name, color, row, col));
        } else if (humanOrComputer.equalsIgnoreCase("Computer")) {
            players.add(new ComputerPlayer(name, color, row, col));
        } else {
            throw new BadConfigFormatException("Player must be Human or Computer: " + line);
        }

        //every player also represents a person card
        deck.add(new Card(name, CardType.PERSON));
    }

    //Weapon line format: Weapon, name
    private void loadWeaponLine(String[] parts, String line)
            throws BadConfigFormatException {

        if (parts.length != 2 || parts[1].trim().isEmpty()) {
            throw new BadConfigFormatException("Invalid setup line: " + line);
        }

        String name = parts[1].trim();

        deck.add(new Card(name, CardType.WEAPON));
    }

    // helper function to decode the color name to a Color object
    private Color convertColor(String colorName) throws BadConfigFormatException {
        switch (colorName.trim().toLowerCase()) {
            case "red":
                return Color.RED;
            case "blue":
                return Color.BLUE;
            case "green":
                return Color.GREEN;
            case "yellow":
                return Color.YELLOW;
            case "orange":
                return Color.ORANGE;
            case "magenta":
                return Color.MAGENTA;
            case "pink":
                return Color.PINK;
            case "cyan":
                return Color.CYAN;
            case "white":
                return Color.WHITE;
            case "black":
                return Color.BLACK;
            case "gray":
                return Color.GRAY;
            default:
                throw new BadConfigFormatException("Unknown player color: " + colorName);
        }
    }

    /**
     * Selects one room, one person, and one weapon
     * for the solution. Deals all remaining cards
     * to the players.
     */
    public void deal() {

        theAnswer = null;

        // Clear all player hands before dealing
        for (Player player : players) {
            player.clearHand();
        }

        // Make sure we have players and all three card types
        if (players.isEmpty() || !hasCardType(CardType.ROOM) || !hasCardType(CardType.PERSON) || !hasCardType(CardType.WEAPON)) {
            return;
        }

        //copy of the deck
        ArrayList<Card> cardsToDeal = new ArrayList<>(deck);

        //randomly select one card of each type
        Card room = pickRandom(cardsToDeal, CardType.ROOM);
        Card person = pickRandom(cardsToDeal, CardType.PERSON);
        Card weapon = pickRandom(cardsToDeal, CardType.WEAPON);

        //store the three cards in the solution
        theAnswer = new Solution(room, person, weapon);

        //remove solution cards from the cards being dealt
        cardsToDeal.remove(room);
        cardsToDeal.remove(person);
        cardsToDeal.remove(weapon);

        // Shuffle the remaining cards
        Collections.shuffle(cardsToDeal, random);

        // Deal cards one at a time to each player
        for (int i = 0; i < cardsToDeal.size(); i++) {
            players.get(i % players.size()).updateHand(cardsToDeal.get(i));
        }
    }

    // Checks whether the deck contains a card of a certain type
    private boolean hasCardType(CardType type) {
        for (Card card : deck) {
            if (card.getCardType() == type) {
                return true;
            }
        }

        return false;
    }

    // Returns a random card of the requested type
    private Card pickRandom(List<Card> cards, CardType type) {

        ArrayList<Card> matchingCards = new ArrayList<>();

        for (Card card : cards) {
            if (card.getCardType() == type) {
                matchingCards.add(card);
            }
        }

        return matchingCards.get(random.nextInt(matchingCards.size()));
    }

    public void loadLayoutConfig() throws BadConfigFormatException, FileNotFoundException {

        List<String[]> rows = new ArrayList<>();

        Scanner scanner = new Scanner(findFile(layoutConfigFile));

        while (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();

            if (!line.isEmpty()) {
                rows.add(line.split(","));
            }
        }

        scanner.close();

        if (rows.isEmpty()) {
            throw new BadConfigFormatException("Layout file is empty");
        }

        numRows = rows.size();
        numColumns = rows.get(0).length;

        if (numColumns == 0) {
            throw new BadConfigFormatException("Layout file doesn't have columns");
        }

        board = new BoardCell[numRows][numColumns];

        //board layout validation and initialization
        for (int row = 0; row < numRows; row++) {
            //every row has the same number of columns?
            if (rows.get(row).length != numColumns) {
                throw new BadConfigFormatException("Inconsistent number of columns in layout file");
            }
            
            for (int col = 0; col < numColumns; col++) {
                //make all board cells
                String value = rows.get(row)[col].trim();
                if (value.isEmpty()) {
                    throw new BadConfigFormatException("Empty cell at row " + row + ", column " + col);
                }
                char initial = value.charAt(0);
                if (!roomMap.containsKey(initial)) {
                    throw new BadConfigFormatException("Layout contains an undefined initial: " + initial);
                }
                board[row][col] = new BoardCell(row, col, value);
                
                //find room centers and label cells
                BoardCell cell = board[row][col];
                Room room = roomMap.get(cell.getInitial());
                if (cell.isRoomCenter()) {
                    room.setCenterCell(cell);
                }
                if (cell.isLabel()) {
                    room.setLabelCell(cell);
                    cell.setLabel(true);
                }
            }
        }

        calcAdjacencies();
    }

    //only walkways and room centers get adjacencies, all other cells stay empty
    private void calcAdjacencies() {
        for (int row = 0; row < numRows; row++) {
            for (int col = 0; col < numColumns; col++) {
                board[row][col].clearAdjList();
            }
        }

        for (int row = 0; row < numRows; row++) {
            for (int col = 0; col < numColumns; col++) {
                BoardCell cell = board[row][col];

                if (cell.isWalkway()) {
                    addWalkwayAdjacencies(cell);
                }

                //secret passage connects this room's center to the other room's center
                if (cell.getSecretPassage() != ' ') {
                    BoardCell center = getRoom(cell).getCenterCell();
                    center.addAdj(getRoom(cell.getSecretPassage()).getCenterCell());
                }
            }
        }
    }

    private void addWalkwayAdjacencies(BoardCell cell) {
        int row = cell.getRow();
        int col = cell.getCol();

        //walkways connect to adjacent walkways (doors are walkways too)
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        for (int[] direction : directions) {
            int newRow = row + direction[0];
            int newCol = col + direction[1];

            if (newRow < 0 || newRow >= numRows || newCol < 0 || newCol >= numColumns) {
                continue;
            }

            BoardCell neighbor = getCell(newRow, newCol);

            if (neighbor.isWalkway()) {
                cell.addAdj(neighbor);
            }
        }

        //doors connect both ways with the center of the room they open into
        if (cell.isDoorway()) {
            BoardCell center = getRoom(getDoorTarget(cell)).getCenterCell();
            cell.addAdj(center);
            center.addAdj(cell);
        }
    }

    //the room cell a door opens into
    private BoardCell getDoorTarget(BoardCell door) {
        int row = door.getRow();
        int col = door.getCol();

        switch (door.getDoorDirection()) {
            case UP:
                return getCell(row - 1, col);
            case DOWN:
                return getCell(row + 1, col);
            case LEFT:
                return getCell(row, col - 1);
            case RIGHT:
                return getCell(row, col + 1);
            default:
                return null;
        }
    }


    //adjacencies are built once in calcAdjacencies()
    public Set<BoardCell> getAdjList(int row, int col) {return getCell(row, col).getAdjList();}

    public void calcTargets(BoardCell startCell, int pathLength) {
        targets = new HashSet<>();

        Set<BoardCell> visited = new HashSet<>();
        visited.add(startCell);

        findTargets(startCell, pathLength, visited);
    }

    private void findTargets(BoardCell current, int steps, Set<BoardCell> visited) {

        for (BoardCell neighbor : current.getAdjList()) {
            if (visited.contains(neighbor)) {
                continue;
            }

            //entering a room ends movement, even if another player is in it
            if (neighbor.isRoomCenter()) {
                targets.add(neighbor);
                continue;
            }

            //players block walkways
            if (neighbor.isOccupied()) {
                continue;
            }

            if (steps == 1) {
                targets.add(neighbor);
            } else {
                visited.add(neighbor);
                findTargets(neighbor, steps - 1, visited);
                visited.remove(neighbor);
            }
        }
    }

    // true only if the room, person and weapon all match the solution
    public boolean checkAccusation(Solution accusation) {return theAnswer.getPerson().equals(accusation.getPerson()) && theAnswer.getRoom().equals(accusation.getRoom()) && theAnswer.getWeapon().equals(accusation.getWeapon()) ? true : false;}

    // ask each player after the suggester, in order, to disprove the suggestion
    public Card handleSuggestion(Solution suggestion, Player suggester) {
        lastDisprover = null;
        int suggesterIndex = players.indexOf(suggester);
        int index = (suggesterIndex + 1) % players.size();

        while (index != suggesterIndex) {
            Card matchingCard = players.get(index).disproveSuggestion(suggestion);
            if (matchingCard != null) {
                lastDisprover = players.get(index);
                return matchingCard;
            }
            index = (index + 1) % players.size();
        }
        return null;
    }

    public void makeAccusation(Player accuser, Solution accusation) {
        boolean correct = checkAccusation(accusation);
        gameOver = true;
        humanCanAccuse = false;
        setTargetHighlights(false);

        String message = accuser.getName() + " accuses " + accusation.getPerson().getCardName()
                + " in the " + accusation.getRoom().getCardName()
                + " with the " + accusation.getWeapon().getCardName() + ".\n\n";
        if (correct) {
            message += "That is correct! " + accuser.getName() + " wins!";
        } else {
            message += "That is not correct. " + accuser.getName() + " loses!\n"
                    + "The answer was " + theAnswer.getPerson().getCardName()
                    + " in the " + theAnswer.getRoom().getCardName()
                    + " with the " + theAnswer.getWeapon().getCardName() + ".";
        }

        showMessage(message, "Game Over");

        // close the game once the player has read the result
        if (!GraphicsEnvironment.isHeadless()) {
            System.exit(0);
        }
    }

    // shows a dialog, or prints to the console when there is no screen (automated runs)
    private void showMessage(String message, String title) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println(title + ": " + message);
        } else {
            JOptionPane.showMessageDialog(null, message, title, JOptionPane.INFORMATION_MESSAGE);
        }
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public Card processSuggestion(Solution suggestion, Player suggester) {
        // 1. move the suggested person into the suggester's room
        BoardCell roomCenter = getRoom(getCell(suggester.getRow(), suggester.getColumn())).getCenterCell();
        for (Player player : players) {
            if (player.getName().equals(suggestion.getPerson().getCardName()) && player != suggester) {
                movePlayer(player, roomCenter);
                player.setMovedBySuggestion(true); // they may stay in this room next turn
                break;
            }
        }

        // 2. ask the other players to disprove it (uses the tested handleSuggestion)
        Card disproveCard = handleSuggestion(suggestion, suggester);

        // 3. the suggester now knows this card
        if (disproveCard != null) {
            suggester.updateSeen(disproveCard);
        }

        // 4. show the guess and the result in the control panel
        if (controlPanel != null) {
            String guess = suggestion.getPerson().getCardName() + ", "
                    + suggestion.getRoom().getCardName() + ", "
                    + suggestion.getWeapon().getCardName();
            controlPanel.setGuess(guess, suggester.getColor());

            if (disproveCard == null) {
                controlPanel.setGuessResult("No new clue", null);
            } else if (suggester instanceof HumanPlayer) {
                // human sees the card and who showed it
                controlPanel.setGuessResult(disproveCard.getCardName() + " (from "
                        + lastDisprover.getName() + ")", lastDisprover.getColor());
            } else {
                // computer: hide the card, only say who disproved it
                controlPanel.setGuessResult("Suggestion disproven by "
                        + lastDisprover.getName(), lastDisprover.getColor());
            }
        }

        // 5. refresh the human's known cards if they just saw a new card
        if (disproveCard != null && suggester instanceof HumanPlayer && knownCardsPanel != null) {
            knownCardsPanel.updatePanels();
        }

        repaintBoard();
        return disproveCard;
    }

    public void setKnownCardsPanel(KnownCardsPanel knownCardsPanel) {
        this.knownCardsPanel = knownCardsPanel;
    }

    public Player getLastDisprover() {
        return lastDisprover;
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);

        // recalculated every time so the board scales when the window is resized
        int cellSize = Math.min(getWidth() / numColumns, getHeight() / numRows);

        // draw every cell first
        for (int row = 0; row < numRows; row++) {
            for (int col = 0; col < numColumns; col++) {
                board[row][col].draw(g, cellSize);
            }
        }

        // draw doors after the cells so neighboring cells don't cover them
        for (int row = 0; row < numRows; row++) {
            for (int col = 0; col < numColumns; col++) {
                board[row][col].drawDoor(g, cellSize);
            }
        }

        // draw room names on top of the cells
        for (Room room : roomMap.values()) {
            room.drawName(g, cellSize);
        }

        // draw players last so they sit on top of everything
        for (Player player : players) {
            player.draw(g, cellSize);
        }
    }

    // gives the board the panels it needs to update during play
    public void setGamePanels(BoardPanel boardPanel, GameControlPanel controlPanel) {
        this.boardPanel = boardPanel;
        this.controlPanel = controlPanel;
    }
    
    // called once after the splash screen closes: marks start cells and runs the human's first turn
    public void startGame() {
        for (Player player : players) {
            getCell(player.getRow(), player.getColumn()).setOccupied(true);
        }

        // start one before the human so nextTurn() lands on the human
        int humanIndex = 0;
        for (int i = 0; i < players.size(); i++) {
            if (players.get(i) instanceof HumanPlayer) {
                humanIndex = i;
                break;
            }
        }
        currentPlayerIndex = (humanIndex - 1 + players.size()) % players.size();
        humanFinished = true;
        nextTurn();
    }

    // handles the NEXT! button: advances to the next player and processes their turn
        public void nextTurn() {
        if (gameOver) {
            return;
        }

        // the game does not advance until the human has moved
        if (!humanFinished) {
            JOptionPane.showMessageDialog(null, "Please finish your turn first!", "Not so fast",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
        Player current = players.get(currentPlayerIndex);

        // roll the die and find where this player can go
        currentRoll = random.nextInt(6) + 1;
        BoardCell start = getCell(current.getRow(), current.getColumn());
        calcTargets(start, currentRoll);

        // rule: a player pulled into a room by a suggestion may stay there this turn
        if (current.wasMovedBySuggestion() && start.isRoomCenter()) {
            targets.add(start);
        }
        current.setMovedBySuggestion(false);

        if (controlPanel != null) {
            controlPanel.setTurn(current, currentRoll);
        }

        if (current instanceof HumanPlayer) {
            processHumanTurn();
        } else {
            processComputerTurn((ComputerPlayer) current);
        }

        repaintBoard();
    }
    // human turn: highlight the targets and wait for a click on the board
    private void processHumanTurn() {
        // the human may accuse at the start of their turn, before moving
        humanCanAccuse = true;
        if (targets.isEmpty()) {
            // stuck: tell the player and let them press NEXT!
            JOptionPane.showMessageDialog(null, "You have no available moves this turn.",
                    "No moves", JOptionPane.INFORMATION_MESSAGE);
            humanFinished = true;
            return;
        }
        humanFinished = false;
        setTargetHighlights(true);
    }

    // computer turn: accusation check, move, then suggestion
    private void processComputerTurn(ComputerPlayer computer) {
        // 1. accuse first if last turn's suggestion could not be disproved
        if (computer.getPendingAccusation() != null) {
            makeAccusation(computer, computer.getPendingAccusation());
            return;
        }

        // 2. move (target is null if the computer is blocked in, so it stays put)
        if (targets.isEmpty()) {
            return;
        }

        BoardCell target = computer.selectTarget(targets);
        if (target == null) {
            return;
        }
        movePlayer(computer, target);

        // 3. entered (or stayed in) a room: make a suggestion
        if (target.isRoomCenter()) {
            Solution suggestion = computer.createSuggestion();
            Card disproveCard = processSuggestion(suggestion, computer);

            // no one disproved it, and the room card isn't in the computer's own hand,
            // so all three cards must be the answer: accuse next turn
            if (disproveCard == null && !computer.getHand().contains(suggestion.getRoom())) {
                computer.setPendingAccusation(suggestion);
            }
        }
    }

    // handles the Make Accusation button (human only, at the start of their turn)
    public void handleAccusationButton() {
        if (gameOver) {
            return;
        }
        if (!(getCurrentPlayer() instanceof HumanPlayer) || !humanCanAccuse) {
            JOptionPane.showMessageDialog(null,
                    "You can only make an accusation at the beginning of your turn.",
                    "Not your turn", JOptionPane.ERROR_MESSAGE);
            return;
        }

        SuggestionDialog dialog = new SuggestionDialog("Make an Accusation", null, deck);
        dialog.setVisible(true); // modal: waits here until Submit or Cancel

        Solution accusation = dialog.getSolution();
        if (accusation == null) {
            return; // cancelled, no penalty
        }
        makeAccusation(getCurrentPlayer(), accusation);
    }

    // handles a click on the board at (row, col)
    public void handleBoardClick(int row, int col) {
        if (gameOver) {
            return;
        }
        // clicks outside the human's move are ignored with a message
        if (currentPlayerIndex < 0 || humanFinished
                || !(players.get(currentPlayerIndex) instanceof HumanPlayer)) {
            JOptionPane.showMessageDialog(null, "It is not your turn to move.", "Wait",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        BoardCell clicked = getCell(row, col);

        // clicking anywhere in a room means the room (its center is the real target)
        if (clicked.isRoom()) {
            Room room = getRoom(clicked);
            if (room != null && room.getCenterCell() != null) {
                clicked = room.getCenterCell();
            }
        }

        if (!targets.contains(clicked)) {
            JOptionPane.showMessageDialog(null, "That is not a valid target.", "Invalid move",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        Player human = players.get(currentPlayerIndex);
        movePlayer(human, clicked);
        setTargetHighlights(false);
        humanFinished = true;
        humanCanAccuse = false; // moving ends the chance to accuse this turn
        repaintBoard();

        // entered (or stayed in) a room: ask for a suggestion
        if (clicked.isRoomCenter()) {
            SuggestionDialog dialog = new SuggestionDialog("Make a Suggestion", getRoom(clicked), deck);
            dialog.setVisible(true); // modal: waits here until Submit or Cancel

            Solution suggestion = dialog.getSolution();
            if (suggestion != null) {
                processSuggestion(suggestion, human);
            }
        }
    }

    // moves a player and keeps the occupied flags correct
    public void movePlayer(Player player, BoardCell target) {
        getCell(player.getRow(), player.getColumn()).setOccupied(false);
        player.setLocation(target.getRow(), target.getCol());
        target.setOccupied(true);

        // another player may still be in the room we just left
        for (Player other : players) {
            getCell(other.getRow(), other.getColumn()).setOccupied(true);
        }
    }

    // turns highlighting on or off for the current targets (whole room for room targets)
    private void setTargetHighlights(boolean on) {
        for (int row = 0; row < numRows; row++) {
            for (int col = 0; col < numColumns; col++) {
                board[row][col].setHighlighted(false);
            }
        }
        if (!on) {
            return;
        }
        for (BoardCell target : targets) {
            if (target.isRoomCenter()) {
                for (int row = 0; row < numRows; row++) {
                    for (int col = 0; col < numColumns; col++) {
                        if (board[row][col].getInitial() == target.getInitial()) {
                            board[row][col].setHighlighted(true);
                        }
                    }
                }
            } else {
                target.setHighlighted(true);
            }
        }
    }

    private void repaintBoard() {
        if (boardPanel != null) {
            boardPanel.repaint();
        }
    }

}