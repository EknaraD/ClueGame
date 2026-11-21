package clueGame;

import java.awt.*;
public class Room {
    private String name;
    private BoardCell centerCell;
    private BoardCell labelCell;

    public Room(String name) {
        this.name = name;
        centerCell = null;
        labelCell = null;
    }

    public String getName() {
        return name;
    }

    public BoardCell getCenterCell() {
        return centerCell;
    }

    public BoardCell getLabelCell() {
        return labelCell;
    }

    public void setCenterCell(BoardCell centerCell) {
        this.centerCell = centerCell;
    }

    public void setLabelCell(BoardCell labelCell) {
        this.labelCell = labelCell;
    }

    public void drawName(Graphics g, int cellSize) {
        if (labelCell == null) {
            return;
        }

        int x = labelCell.getColumn() * cellSize;
        // drawString uses the text baseline, so move down one cell
        int y = (labelCell.getRow() + 1) * cellSize;

        g.setColor(Color.BLUE);
        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(cellSize / 2, 8)));
        g.drawString(name, x, y);
    }
}
