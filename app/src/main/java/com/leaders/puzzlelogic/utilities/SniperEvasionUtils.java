package com.leaders.puzzlelogic.utilities;

import androidx.annotation.NonNull;

import com.leaders.app.utilities.LbeUtils;
import com.leaders.gamelogic.actions.CharacterActionMotion;
import com.leaders.gamelogic.actions.CharacterActionTarget;
import com.leaders.gamelogic.entities.Board;
import com.leaders.gamelogic.entities.Cell;
import com.leaders.gamelogic.entities.Character;
import com.leaders.gamelogic.entities.Position;
import com.leaders.gamelogic.enums.CharacterMotionType;
import com.leaders.gamelogic.enums.CharacterType;
import com.leaders.gamelogic.enums.TeamColor;
import com.leaders.gamelogic.queries.BoardQuery;

import java.util.Collections;
import java.util.List;


public class SniperEvasionUtils {
    private SniperEvasionUtils(){
        throw new AssertionError("Cannot instantiate utility class");
    }


    /**
     * Finds the character motions required to escape the leader in the Puzzle #40 configuration.
     * <p>
     * Validates the positions of mandatory characters and determines the available escape
     * or capture moves based on the current board configuration.
     *
     * @param board the board representing the current puzzle configuration
     * @return a list of possible character action motions to enable the leader's escape;
     *         an empty list if no escape is possible
     * @throws IllegalStateException if a mandatory character is not found at its expected position
     */
    @NonNull
    public static List<CharacterActionMotion> findEscapeMotions(@NonNull Board board) {
        // Only handles the Puzzle #40 configuration

        // First we check the position of mandatory characters
        checkPosition(board, CharacterType.Sniper, "B2");
        checkPosition(board, CharacterType.LeaderQueen, "G4");
        checkPosition(board, CharacterType.Wanderer, "A1");
        checkPosition(board, CharacterType.Illusionist, "E1");

        // Then we check if the leader can espace by moving to G3 or F5
        if (!hasCharacterAt(board, CharacterType.Hermit, "G3")) {
            return Collections.singletonList(createMovementMotion(board, "G4", "G3"));
        }
        if (!hasCharacterAt(board, CharacterType.Cub, "F5")) {
            return Collections.singletonList(createMovementMotion(board, "G4", "F5"));
        }

        // If the vermilion leader blocks the illusionist's swap, the queen cannot escape
        if (hasCharacterAt(board, CharacterType.LeaderVermilion, "D2")) {
            return Collections.emptyList();
        }
        // If the vermilion is at C2, it can be captured by the wanderer and illusionist
        if (hasCharacterAt(board, CharacterType.LeaderVermilion, "C2")) {
            return List.of(
                    createMovementMotion(board, "A1", "B1"),
                    createMovementMotion(board, "E1", "D2")
            );
        }

        // The illusionist can protect its leader by moving the sniper out of the way
        return Collections.singletonList(createSwapMotion(board, "E1", "B2"));
    }

    /**
     * Creates a movement motion for a character from the specified source position
     * to the specified destination position.
     *
     * @param board the board containing the character
     * @param src the LBE export string identifying the source position
     * @param dest the LBE export string identifying the destination position
     * @return the movement motion for the character
     */
    @NonNull
    private static CharacterActionMotion createMovementMotion(@NonNull Board board,
                                                        @NonNull String src,
                                                        @NonNull String dest) {
        Position srcPos = getPosition(src);
        Character srcCharacter = BoardQuery.getNonNullCharacterAt(board, srcPos);

        return new CharacterActionMotion(
                CharacterMotionType.Move,
                List.of(new CharacterActionTarget(srcCharacter, srcPos, getPosition(dest)))
        );
    }

    /**
     * Creates a swap motion for the characters at the specified source and target positions.
     *
     * @param board the board containing the characters
     * @param source the LBE export string identifying the source position
     * @param target the LBE export string identifying the target position
     * @return the swap motion for the two characters
     */
    @NonNull
    private static CharacterActionMotion createSwapMotion(@NonNull Board board,
                                                          @NonNull String source,
                                                          @NonNull String target) {
        Position sourcePos = getPosition(source);
        Position targetPos = getPosition(target);
        Character srcCharacter = BoardQuery.getNonNullCharacterAt(board, sourcePos);
        Character targetCharacter = BoardQuery.getNonNullCharacterAt(board, targetPos);

        return new CharacterActionMotion(
                CharacterMotionType.Move,
                List.of(
                        new CharacterActionTarget(srcCharacter, sourcePos, targetPos),
                        new CharacterActionTarget(targetCharacter, targetPos, sourcePos)
                )
        );
    }

    /**
     * Verifies that a character of the specified type is present at the position
     * identified by the given LBE export string.
     *
     * @param board the board to check
     * @param characterType the expected character type
     * @param lbeExport the LBE export string identifying the position
     * @throws IllegalStateException if no character of the specified type is found
     *                                at the given position
     */
    private static void checkPosition(@NonNull Board board,
                                      @NonNull CharacterType characterType,
                                      @NonNull String lbeExport) {
        if (!hasCharacterAt(board, characterType, lbeExport)) {
            throw new IllegalStateException(characterType + " not found at " + lbeExport);
        }
    }

    /**
     * Checks whether a character of the specified type is present at the position
     * extracted from the given LBE export string.
     *
     * @param board the board to check
     * @param characterType the expected character type
     * @param lbeExport the LBE export string identifying the position
     * @return {@code true} if a character of the specified type is present at the position,
     *         {@code false} otherwise
     */
    private static boolean hasCharacterAt(@NonNull Board board,
                                          @NonNull CharacterType characterType,
                                          @NonNull String lbeExport) {
        Character character = board.getCell(getPosition(lbeExport)).getCharacter();
        return character != null && character.getCharacterType() == characterType;
    }

    /**
     * Retrieves the position from an LBE export string.
     *
     * @param lbeExport the LBE export string
     * @return the position extracted from the LBE export string
     */
    private static Position getPosition(@NonNull String lbeExport) {
        return LbeUtils.getPositionFromExportStr(null, lbeExport);
    }

    /**
     * Checks whether the specified team's leader is within the opposing sniper's range.
     *
     * @param board the board to check
     * @param leaderTeamColor the color of the leader's team
     * @return {@code true} if the leader is within the opposing sniper's range,
     *         {@code false} otherwise
     * @throws IllegalStateException if the leader or the opposing sniper is missing
     */
    public static boolean isLeaderInSniperRange(@NonNull Board board, @NonNull TeamColor leaderTeamColor) {
        return isInSniperRange(
                getSniperCell(board, leaderTeamColor.getOpposite()),
                getLeaderCell(board, leaderTeamColor)
        );
    }

    /**
     * Returns the leader's cell for the specified team.
     *
     * @param board the board to search
     * @param teamColor the color of the team
     * @return the cell occupied by the team's leader
     * @throws IllegalStateException if the team's leader is missing
     */
    @NonNull
    private static Cell getLeaderCell(@NonNull Board board, @NonNull TeamColor teamColor) {
        Cell leaderCell = BoardQuery.findLeaderCell(board, teamColor);
        if (leaderCell == null) {
            throw new IllegalStateException("Invalid sniper escape search: leader missing for team " + teamColor);
        }
        return leaderCell;
    }

    /**
     * Returns a cell occupied by a sniper of the specified team.
     *
     * @param board the board to search
     * @param teamColor the color of the team
     * @return a cell occupied by a sniper of the specified team
     * @throws IllegalStateException if no sniper is found for the specified team
     */
    @NonNull
    private static Cell getSniperCell(@NonNull Board board, @NonNull TeamColor teamColor) {
        return BoardQuery.findCharacterCells(
                board, teamColor, CharacterType.Sniper
        ).stream().findFirst().orElseThrow(() ->
                new IllegalStateException("Invalid sniper escape search: sniper missing for team " + teamColor.getOpposite())
        );
    }

    /**
     * Checks whether the target cell is within the sniper's attack range.
     *
     * @param sniperCell the cell occupied by the sniper
     * @param targetCell the cell to check
     * @return {@code true} if the cells are aligned and their distance is at least 3,
     *         {@code false} otherwise
     */
    private static boolean isInSniperRange(@NonNull Cell sniperCell, @NonNull Cell targetCell) {
        return sniperCell.getPosition().isAligned(targetCell.getPosition()) &&
                sniperCell.getPosition().distanceTo(targetCell.getPosition()) >= 3;
    }

    /**
     * Checks whether the specified team has at least one sniper on the board.
     *
     * @param board the board to check
     * @param teamColor the color of the team
     * @return {@code true} if the team has at least one sniper, {@code false} otherwise
     */
    private static boolean hasSniper(@NonNull Board board, @NonNull TeamColor teamColor) {
        return !BoardQuery.findCharacterCells(board, teamColor, CharacterType.Sniper).isEmpty();
    }

    /**
     * Checks whether the specified team's leader is threatened by an opposing sniper.
     *
     * @param board the board to check
     * @param teamColor the color of the leader's team
     * @return {@code true} if the opposing team has a sniper within range of the leader,
     *         {@code false} otherwise
     * @throws IllegalStateException if the leader or the opposing sniper is missing
     */
    public static boolean isLeaderThreatened(@NonNull Board board, @NonNull TeamColor teamColor) {
        return hasSniper(board, teamColor.getOpposite()) && isLeaderInSniperRange(board, teamColor);
    }
}
