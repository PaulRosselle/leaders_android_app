package com.leaders.puzzlelogic.utilities;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.leaders.gamelogic.entities.Cell;
import com.leaders.gamelogic.entities.Character;
import com.leaders.gamelogic.entities.Game;
import com.leaders.gamelogic.entities.GameHistory;
import com.leaders.gamelogic.entities.PlayableCharacter;
import com.leaders.gamelogic.entities.Position;
import com.leaders.gamelogic.enums.TeamColor;
import com.leaders.gamelogic.historyentries.IPhase;
import com.leaders.gamelogic.historyentries.segments.ActionsPhase;
import com.leaders.gamelogic.queries.BoardQuery;
import com.leaders.gamelogic.queries.CharacterAbilityQuery;
import com.leaders.gamelogic.queries.GameHistoryQuery;
import com.leaders.gamelogic.queries.PlayabilityQuery;
import com.leaders.puzzlelogic.entities.CellComparator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GameStateHashUtils {
    private static final char SECTION_SEPARATOR = ';';
    private static final char TEAM_SEPARATOR = '=';
    private static final char BLACK_PREFIX = 'b';
    private static final char WHITE_PREFIX = 'w';

    private static final String HASH_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int[] POSITION_COLUMN_OFFSETS = {0, 4, 9, 15, 22, 28, 33};

    private static final int FLAG_CAN_ACT = 1;
    private static final int FLAG_PLAYABLE = 1 << 1;
    private static final int FLAG_MANDATORY = 1 << 2;
    private static final int FLAG_CAN_USE_ACTIVE_ABILITY = 1 << 3;
    private static final int FLAG_FROGIFIED = 1 << 4;

    private GameStateHashUtils() {
        throw new AssertionError("Cannot instantiate utility class");
    }

    /**
     * Creates a hash string representing the current game state for the current turn.
     *
     * <p>Format: {@code b=<tokens>;w=<tokens>}. Empty team sections are omitted.
     * Each token is 3 characters wide: character type, position, flags.</p>
     *
     * @param game the current game
     * @param gameHistory the game history used to determine the current phase and playable characters
     * @return the hash of the game state
     * @throws IllegalArgumentException if the current phase is not an {@link ActionsPhase}
     * @throws NullPointerException if {@code game} or {@code gameHistory} is {@code null}
     */
    @NonNull
    public static String createHash(@NonNull Game game, @NonNull GameHistory gameHistory) {
        IPhase currentPhase = GameHistoryQuery.findCurrentPhase(gameHistory);
        if (!(currentPhase instanceof ActionsPhase)) {
            throw new IllegalArgumentException("In progress actions phase required");
        }
        ActionsPhase actionsPhase = (ActionsPhase) currentPhase;

        Map<UUID, PlayableCharacter> playableById = new HashMap<>();
        for (PlayableCharacter playable : PlayabilityQuery.getPlayableCharacters(game, gameHistory)) {
            playableById.put(playable.getCharacter().getId(), playable);
        }

        List<Cell> characterCells = BoardQuery.findCharacterCells(game.getBoard(), null, null);
        characterCells.sort(new CellComparator());

        StringBuilder blackBuilder = new StringBuilder();
        StringBuilder whiteBuilder = new StringBuilder();

        for (Cell cell : characterCells) {
            Character character = cell.getCharacter();
            StringBuilder target = character.getTeamColor() == TeamColor.Black ? blackBuilder : whiteBuilder;

            int flags = computeFlags(game, actionsPhase, character, playableById.get(character.getId()));

            target.append(HASH_ALPHABET.charAt(character.getCharacterType().ordinal()))
                    .append(createPositionHash(cell.getPosition()))
                    .append(HASH_ALPHABET.charAt(flags));
        }

        // Here 6 = length(BLACK_PREFIX) + length(WHITE_PREFIX)
        StringBuilder result = new StringBuilder(blackBuilder.length() + whiteBuilder.length() + 6);
        appendSection(result, BLACK_PREFIX, blackBuilder);
        appendSection(result, WHITE_PREFIX, whiteBuilder);
        return result.toString();
    }

    private static int computeFlags(@NonNull Game game,
                                    @NonNull ActionsPhase actionsPhase,
                                    @NonNull Character character,
                                    @Nullable PlayableCharacter playable) {
        int flags = 0;

        if (CharacterAbilityQuery.canAct(game, actionsPhase, character)) {
            flags |= FLAG_CAN_ACT;
        }
        if (game.getTransformedState(character.getId()) != null) {
            flags |= FLAG_FROGIFIED;
        }
        if (playable != null) {
            flags |= FLAG_PLAYABLE;
            if (playable.isMandatory()) {
                flags |= FLAG_MANDATORY;
            }
            if (playable.canUseActiveAbility()) {
                flags |= FLAG_CAN_USE_ACTIVE_ABILITY;
            }
        }
        return flags;
    }

    private static void appendSection(@NonNull StringBuilder result,
                                      char prefix,
                                      @NonNull StringBuilder tokens) {
        if (tokens.length() == 0) {
            return;
        }
        if (result.length() > 0) {
            result.append(SECTION_SEPARATOR);
        }
        result.append(prefix).append(TEAM_SEPARATOR).append(tokens);
    }

    @NonNull
    private static String createPositionHash(@NonNull Position position) {
        return String.valueOf(HASH_ALPHABET.charAt(
                POSITION_COLUMN_OFFSETS[position.getX()] + position.getY()));
    }
}