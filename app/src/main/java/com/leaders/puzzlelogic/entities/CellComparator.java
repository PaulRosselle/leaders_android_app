package com.leaders.puzzlelogic.entities;

import com.leaders.gamelogic.entities.Cell;
import com.leaders.gamelogic.entities.Character;

import java.util.Comparator;

public final class CellComparator implements Comparator<Cell> {

    @Override
    public int compare(Cell a, Cell b) {
        Character characterA = a.getCharacter();
        Character characterB = b.getCharacter();

        if (characterA == null || characterB == null) {
            throw new IllegalStateException("Cannot compare cells without characters");
        }

        int comparison;

        comparison = Integer.compare(characterA.getTeamColor().ordinal(), characterB.getTeamColor().ordinal());
        if (comparison != 0) {
            return comparison;
        }

        comparison = Integer.compare(characterA.getCharacterType().ordinal(), characterB.getCharacterType().ordinal());
        if (comparison != 0) {
            return comparison;
        }

        comparison = Integer.compare(a.getPosition().getQ(), b.getPosition().getQ());
        if (comparison != 0) {
            return comparison;
        }

        comparison = Integer.compare(a.getPosition().getR(), b.getPosition().getR());
        if (comparison != 0) {
            return comparison;
        }

        return Integer.compare(a.getPosition().getS(), b.getPosition().getS());
    }
}
