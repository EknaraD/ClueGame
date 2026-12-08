package clueGame;

import java.util.HashSet;
import java.util.Set;
import java.awt.*;

public class BoardCell {

    private int row;
    private int col;
    private char initial;
    private DoorDirection doorDirection;
    private boolean roomLabel;
    private boolean roomCenter;
    private char secretPassage;
    private Set<BoardCell> adjList;

    private boolean occupied;
    private boolean highlighted;

    public BoardCell(int row, int col, String value) {

        this.row = row;
        this.col = col;

        initial = value.charAt(0);
        doorDirection = DoorDirection.NONE;
        roomLabel = false;
        roomCenter = false;
        secretPassage = ' ';
        occupied = false;
        highlighted = false;

        adjList = new HashSet<>();

        if (value.length() > 1) {

            char symbol = value.charAt(1);

            if (symbol == '#') {
                roomLabel = true;
            } else if (symbol == '*') {
                roomCenter = true;
            } else if (symbol == '^') {
                doorDirection = DoorDirection.UP;
            } else if (symbol == 'v') {
                doorDirection = DoorDirection.DOWN;
            } else if (symbol == '<') {
                doorDirection = DoorDirection.LEFT;
            } else if (symbol == '>') {
                doorDirection = DoorDirection.RIGHT;
            } else if (Character.isLetter(symbol)) {
                secretPassage = symbol;
            }
        }
    }

    private void setSecretPassage() {
        switch (initial) {
            case 'S':
                secretPassage = 'K';
                break;
            case 'K':
                secretPassage = 'S';
                break;
            case 'O':
                secretPassage = 'C';
                break;
            case 'C':
                secretPassage = 'O';
                break;
            default:
                secretPassage = ' ';
                break;
        }
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public int getColumn() {
        return col;
    }

    public char getInitial() {
        return initial;
    }

    public DoorDirection getDoorDirection() {
        return doorDirection;
    }

    public boolean isDoorway() {
        return doorDirection != DoorDirection.NONE;
    }

    public boolean isRoomCenter() {
        return roomCenter;
    }

    public boolean isLabel() {
        return roomLabel;
    }

    public void setLabel(boolean roomLabel) {
        this.roomLabel = roomLabel;
    }

    public char getSecretPassage() {
        return secretPassage;
    }

    public boolean isRoom() {
        return initial != 'W' && initial != 'X';
    }

    public boolean isWalkway() {
        return initial == 'W';
    }

    public boolean isOccupied() {
        return occupied;
    }

    public void setOccupied(boolean occupied) {
        this.occupied = occupied;
    }

    // Checks whether this cell is highlighted as a valid target
    public boolean isHighlighted() {
        return highlighted;
    }

    // Turns target highlighting on or off
    public void setHighlighted(boolean highlighted) {
        this.highlighted = highlighted;
    }

    public void addAdj(BoardCell cell) {
        adjList.add(cell);
    }

    public Set<BoardCell> getAdjList() {
        return adjList;
    }

    public void clearAdjList() {
        adjList.clear();
    }

    // Draws a cell using a square cell size
    public void draw(Graphics g, int cellSize) {

        int x = col * cellSize;
        int y = row * cellSize;

        drawCellBackground(g, x, y, cellSize, cellSize);

    }

    // Draws a cell using separate width and height
    public void draw(Graphics g, int cWidth, int cHeight) {

        int x = col * cWidth;
        int y = row * cHeight;

        drawCellBackground(g, x, y, cWidth, cHeight);

        // Draw door indicators
        if (isDoorway()) {

            Graphics2D g2 = (Graphics2D) g;

            g2.setColor(Color.BLUE);
            g2.setStroke(new BasicStroke(4));

            switch (doorDirection) {

                case UP:
                    g2.drawLine(x, y, x + cWidth, y);
                    break;

                case DOWN:
                    g2.drawLine(x, y + cHeight,
                            x + cWidth, y + cHeight);
                    break;

                case LEFT:
                    g2.drawLine(x, y, x, y + cHeight);
                    break;

                case RIGHT:
                    g2.drawLine(x + cWidth, y,
                            x + cWidth, y + cHeight);
                    break;

                default:
                    break;
            }

            // Reset drawing thickness
            g2.setStroke(new BasicStroke(1));
        }
    }

    // Draws the background, border, and highlighting
    private void drawCellBackground(
            Graphics g, int x, int y, int width, int height) {

        Color lightBlue = new Color(93, 203, 255);

        // Background color based on cell type
        if (highlighted) {
            g.setColor(Color.GREEN);
        } else if (isWalkway()) {
            g.setColor(lightBlue);
        } else if (initial == 'X') {
            g.setColor(Color.BLACK);
        } else {
            g.setColor(Color.LIGHT_GRAY);
        }

        g.fillRect(x, y, width, height);

        // Black border around cell
        g.setColor(Color.BLACK);
        g.drawRect(x, y, width, height);
    }

    // Draws the door using a square cell size
    public void drawDoor(Graphics g, int cellSize) {

        if (!isDoorway()) {
            return;
        }

        int x = col * cellSize;
        int y = row * cellSize;

        int thickness = Math.max(cellSize / 5, 2);

        g.setColor(Color.BLUE);

        switch (doorDirection) {

            case UP:
                g.fillRect(x, y, cellSize, thickness);
                break;

            case DOWN:
                g.fillRect(x, y + cellSize - thickness,
                        cellSize, thickness);
                break;

            case LEFT:
                g.fillRect(x, y, thickness, cellSize);
                break;

            case RIGHT:
                g.fillRect(x + cellSize - thickness, y,
                        thickness, cellSize);
                break;

            default:
                break;
        }
    }
}