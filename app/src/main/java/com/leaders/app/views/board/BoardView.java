package com.leaders.app.views.board;

import android.animation.LayoutTransition;
import android.content.Context;
import android.util.AttributeSet;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;

import com.leaders.R;
import com.leaders.app.entities.LeadersApplication;
import com.leaders.app.entities.Settings;
import com.leaders.app.enums.BoardOrientation;
import com.leaders.app.enums.CharacterSkinType;
import com.leaders.app.views.character.CharacterDisplay;
import com.leaders.app.views.character.CharacterDisplayPool;
import com.leaders.app.views.character.CharacterView;
import com.leaders.app.views.character.OnCharacterDisplayClickListener;
import com.leaders.app.views.character.OnCharacterDisplayLongClickListener;
import com.leaders.gamelogic.entities.Board;
import com.leaders.gamelogic.entities.Cell;
import com.leaders.gamelogic.entities.Position;
import com.leaders.gamelogic.entities.TransformedCharacter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public abstract class BoardView extends ConstraintLayout {
    private static final float CHARACTER_SIZE_TO_BOARD_RATIO = 0.1410f;
    public static final float HEIGHT_TO_WIDTH_RATIO = 1177f / 1024f;
    public static final float PLAYER_HEADER_TO_HEIGHT_RATIO = 72f / 1177f;

    protected ImageView imvBoard;
    private final List<CellView> cellViews;
    private final CharacterDisplayPool characterDisplayPool;

    @NonNull
    protected final Map<Position, CellView> cellViewsMap;
    @NonNull
    protected final Map<Position, CharacterDisplay> characterDisplayMap;

    @NonNull
    protected BoardOrientation orientation;
    protected boolean isCellPositionVisible;
    protected boolean alwaysUseDefaultSkins;

    private OnCharacterDisplayClickListener onCharacterDisplayClickListener;
    private OnCharacterDisplayLongClickListener onCharacterLongClickListener;

    private final Settings settings;


    public BoardView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        cellViews = new ArrayList<>();
        cellViewsMap = new HashMap<>();
        characterDisplayMap = new HashMap<>();
        if (isInEditMode()) {
            settings = new Settings();
        } else {
            settings = ((LeadersApplication) context.getApplicationContext()).getSettings();
        }

        inflate(context, R.layout.view_board, this);

        imvBoard = findViewById(R.id.imvBoard_vwBoard);
        ConstraintLayout flyCharacters = findViewById(R.id.flyCharacters_vwBoard);
        ConstraintLayout flyEffects = findViewById(R.id.flyEffects_vwBoard);
        initCellViews();
        characterDisplayPool = new CharacterDisplayPool(getContext(), flyCharacters, flyEffects);

        setOrientation(BoardOrientation.Default);
        isCellPositionVisible = false;
        alwaysUseDefaultSkins = false;

        // Allow us to control better children animations using PropertyAnimators
        disableTransitions(this);
        disableTransitions(flyCharacters);
        disableTransitions(flyEffects);
    }

    private void disableTransitions(@NonNull ConstraintLayout constraintLayout) {
        LayoutTransition boardTransition = constraintLayout.getLayoutTransition();
        if (boardTransition != null) {
            boardTransition.disableTransitionType(LayoutTransition.APPEARING);
            boardTransition.disableTransitionType(LayoutTransition.DISAPPEARING);
            boardTransition.disableTransitionType(LayoutTransition.CHANGE_APPEARING);
            boardTransition.disableTransitionType(LayoutTransition.CHANGE_DISAPPEARING);
            boardTransition.disableTransitionType(LayoutTransition.CHANGING);
        }
    }

    private int[] getCellViewIds() {
        return new int[] {
                R.id.cvC0R0_vwBoard, R.id.cvC0R1_vwBoard, R.id.cvC0R2_vwBoard, R.id.cvC0R3_vwBoard,

                R.id.cvC1R0_vwBoard, R.id.cvC1R1_vwBoard, R.id.cvC1R2_vwBoard, R.id.cvC1R3_vwBoard,
                R.id.cvC1R4_vwBoard,

                R.id.cvC2R0_vwBoard, R.id.cvC2R1_vwBoard, R.id.cvC2R2_vwBoard, R.id.cvC2R3_vwBoard,
                R.id.cvC2R4_vwBoard, R.id.cvC2R5_vwBoard,

                R.id.cvC3R0_vwBoard, R.id.cvC3R1_vwBoard, R.id.cvC3R2_vwBoard, R.id.cvC3R3_vwBoard,
                R.id.cvC3R4_vwBoard, R.id.cvC3R5_vwBoard, R.id.cvC3R6_vwBoard,

                R.id.cvC4R0_vwBoard, R.id.cvC4R1_vwBoard, R.id.cvC4R2_vwBoard, R.id.cvC4R3_vwBoard,
                R.id.cvC4R4_vwBoard, R.id.cvC4R5_vwBoard,

                R.id.cvC5R0_vwBoard, R.id.cvC5R1_vwBoard, R.id.cvC5R2_vwBoard, R.id.cvC5R3_vwBoard,
                R.id.cvC5R4_vwBoard,

                R.id.cvC6R0_vwBoard, R.id.cvC6R1_vwBoard, R.id.cvC6R2_vwBoard, R.id.cvC6R3_vwBoard
        };
    }

    private void initCellViews() {
        for (int cellViewId : getCellViewIds()) {
            cellViews.add(findViewById(cellViewId));
        }
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);

        final int characterDisplaySize = getCharacterDisplaySize(width);
        characterDisplayPool.setDisplaysSize(characterDisplaySize);
        for (CharacterDisplay display : characterDisplayMap.values()) {
            display.setSize(characterDisplaySize);
        }
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (changed) {
            // Les cases ne sont à leur position finale qu'après le layout des enfants
            post(this::syncCharacterDisplayPositions);
        }
    }

    private void syncCharacterDisplayPositions() {
        for (Map.Entry<Position, CharacterDisplay> entry : characterDisplayMap.entrySet()) {
            CellView cellView = getCellView(entry.getKey());
            entry.getValue().setPosition(cellView.getX(), cellView.getY());
        }
    }

    public int getCharacterDisplaySize() {
        return getCharacterDisplaySize(getWidth());
    }

    private int getCharacterDisplaySize(int boardWidth) {
        return Math.round(boardWidth * CHARACTER_SIZE_TO_BOARD_RATIO);
    }

    public final void setOrientation(@NonNull BoardOrientation orientation) {
        this.orientation = orientation;

        cellViewsMap.clear();

        // Depending on the board orientation we add the tile in index order or in reverse
        int cellViewIdx = 0;
        int cellViewIdxStep = 1;
        if (orientation == BoardOrientation.Rotated) {
            cellViewIdx = cellViews.size() - 1;
            cellViewIdxStep = -1;
        }

        for (int x = 0; x < Board.COLUMN_COUNT; x++) {
            for (int y = 0; y < Board.getRowCount(x); y++) {
                Position position = new Position(x, y);
                CellView cellView = cellViews.get(cellViewIdx);
                cellViewsMap.put(position, cellView);

                cellViewIdx += cellViewIdxStep;
            }
        }

        // Since Position -> CellView mapping can have changed, we must update character
        // displays so they stay on top of their corresponding cell position
        for (Map.Entry<Position, CharacterDisplay> entry : characterDisplayMap.entrySet()) {
            CellView cellView = getCellView(entry.getKey());
            entry.getValue().setPosition(cellView.getX(), cellView.getY());
        }

        setCellPositionVisible(isCellPositionVisible);
    }

    @NonNull
    public BoardOrientation getOrientation() {
        return orientation;
    }

    public final void setBoard(@NonNull Board board) {
        clearTargets();

        for (Cell cell : board.getCells().values()) {
            Position cellPosition = cell.getPosition();
            CharacterDisplay characterDisplay = characterDisplayMap.get(cellPosition);

            if (cell.getCharacter() != null) {
                if (characterDisplay == null) {
                    characterDisplay = acquireCharacterDisplay(cellPosition);
                }

                CharacterView characterView = characterDisplay.getCharacterView();
                characterView.setVisibility(VISIBLE);
                characterView.setCharacter(
                        cell.getCharacter(),
                        alwaysUseDefaultSkins ? CharacterSkinType.Default :
                                settings.getCharacterSkin(cell.getCharacter())
                );
                characterView.bringToFront();

                CellView cellView = getCellView(cellPosition);
                characterDisplay.setPosition(cellView.getX(), cellView.getY());

            } else if (characterDisplay != null) {
                releaseCharacterDisplay(cellPosition);
            }
        }
    }

    @NonNull
    public final CharacterDisplay acquireCharacterDisplay(@NonNull Position position) {
        CharacterDisplay characterDisplay = characterDisplayPool.acquire();

        characterDisplay.setOnClickListener(onCharacterDisplayClickListener);
        characterDisplay.setOnCharacterLongClickListener(onCharacterLongClickListener);

        characterDisplayMap.put(position, characterDisplay);
        return characterDisplay;
    }

    public final void releaseCharacterDisplay(@NonNull Position position) {
        CharacterDisplay characterDisplay = Objects.requireNonNull(characterDisplayMap.remove(position),
                "CharacterDisplay to release not found");

        characterDisplay.setOnClickListener(null);
        characterDisplay.setOnCharacterLongClickListener(null);

        characterDisplayPool.release(characterDisplay);
    }

    public final void moveCharacterDisplay(@NonNull Position originPos, @NonNull Position destPos) {
        CharacterDisplay characterDisplay = characterDisplayMap.remove(originPos);
        characterDisplayMap.put(destPos, characterDisplay);
    }

    public final void moveCharacterDisplays(@NonNull List<Position> originPositions,
                                            @NonNull List<Position> destinationPositions) {
        if (originPositions.size() != destinationPositions.size()) {
            throw new IllegalArgumentException("Cannot move a character display without an origin and a destination");
        }

        List<CharacterDisplay> movedDisplays = new ArrayList<>();
        for (Position position : originPositions) {
            movedDisplays.add(characterDisplayMap.remove(position));
        }

        for (int i = 0; i < destinationPositions.size(); i++) {
            characterDisplayMap.put(destinationPositions.get(i), movedDisplays.get(i));
        }
    }

    public final void clearTargets() {
        for (Position position : cellViewsMap.keySet()) {
            getCellView(position).clearTarget();
            CharacterDisplay characterDisplay = characterDisplayMap.get(position);
            if (characterDisplay != null) {
                characterDisplay.clearTarget();
            }
        }
    }

    @NonNull
    public final CellView getCellView(@NonNull Position position) {
        return Objects.requireNonNull(cellViewsMap.get(position), "No CellView found at Position:" + position);
    }

    @NonNull
    public final CharacterDisplay getCharacterDisplay(@NonNull Position position) {
        return Objects.requireNonNull(characterDisplayMap.get(position), "No CharacterDisplay found at Position:" + position);
    }

    private int getCellPositionResId() {
        return orientation == BoardOrientation.Rotated ?
                R.drawable.cell_positions_rotated : R.drawable.cell_positions;
    }

    public final void setCellPositionVisible(boolean visible) {
        isCellPositionVisible = visible;
        if (visible) {
            imvBoard.setForeground(ContextCompat.getDrawable(getContext(), getCellPositionResId()));
        } else {
            imvBoard.setForeground(null);
        }
    }

    public final void setAlwaysUseDefaultSkins(boolean alwaysUseDefaultSkins) {
        this.alwaysUseDefaultSkins = alwaysUseDefaultSkins;
    }

    public final boolean isCellPositionVisible() {
        return isCellPositionVisible;
    }

    public final void updateTransformedDisplays(@Nullable List<TransformedCharacter> transformedCharacters) {
        for (Map.Entry<Position, CharacterDisplay> entry : characterDisplayMap.entrySet()) {
            entry.getValue().applyTransformedCharacter(
                    findTransformedCharacterAt(transformedCharacters, entry.getKey()),
                    settings.getCharacterSkins()
            );
        }
    }

    @Nullable
    private TransformedCharacter findTransformedCharacterAt(@Nullable List<TransformedCharacter> transformedCharacters,
                                                            @NonNull Position position) {
        if (transformedCharacters != null) {
            for (TransformedCharacter transformedCharacter : transformedCharacters) {
                if (transformedCharacter.getPosition().equals(position)) {
                    return transformedCharacter;
                }
            }
        }

        return null;
    }

    protected void setOnCellClickListener(OnClickListener onCellClickListener) {
        for (CellView cellView : cellViews) {
            cellView.setOnClickListener(onCellClickListener);
        }
    }

    protected void setOnCharacterDisplayClickListener(OnCharacterDisplayClickListener onCharacterDisplayClickListener) {
        this.onCharacterDisplayClickListener = onCharacterDisplayClickListener;

        for (CharacterDisplay characterDisplay : characterDisplayMap.values()) {
            characterDisplay.setOnClickListener(onCharacterDisplayClickListener);
        }
    }

    public void setOnCharacterLongClickListener(OnCharacterDisplayLongClickListener onCharacterLongClickListener) {
        this.onCharacterLongClickListener = onCharacterLongClickListener;

        for (CharacterDisplay characterDisplay : characterDisplayMap.values()) {
            characterDisplay.setOnCharacterLongClickListener(onCharacterLongClickListener);
        }
    }
}
