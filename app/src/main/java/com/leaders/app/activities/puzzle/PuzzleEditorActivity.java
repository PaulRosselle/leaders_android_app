package com.leaders.app.activities.puzzle;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.leaders.R;
import com.leaders.app.activities.BaseActivity;
import com.leaders.app.entities.CorruptedDataDialog;
import com.leaders.app.entities.LeadersApplication;
import com.leaders.app.entities.Settings;
import com.leaders.app.enums.ActivityTransitionType;
import com.leaders.app.enums.ActivityType;
import com.leaders.app.enums.AnimationSpeed;
import com.leaders.app.enums.PuzzleSource;
import com.leaders.app.utilities.BoardFitUtils;
import com.leaders.app.utilities.CharacterTypeUtils;
import com.leaders.app.utilities.ExtraUtils;
import com.leaders.app.utilities.JsonUtils;
import com.leaders.app.utilities.PuzzleExportUtils;
import com.leaders.app.utilities.PuzzleImportUtils;
import com.leaders.app.views.ActionsMenuView;
import com.leaders.app.views.board.BoardView;
import com.leaders.app.views.board.CellView;
import com.leaders.app.animators.CharacterActionAnimator;
import com.leaders.app.views.character.CharacterDisplay;
import com.leaders.app.views.puzzle.PuzzleDetailsView;
import com.leaders.gamelogic.actions.CharacterActionMotion;
import com.leaders.gamelogic.actions.CharacterActionTarget;
import com.leaders.gamelogic.entities.Cell;
import com.leaders.gamelogic.entities.Game;
import com.leaders.gamelogic.entities.GameContext;
import com.leaders.gamelogic.entities.GameHistory;
import com.leaders.gamelogic.entities.PlayableCharacter;
import com.leaders.gamelogic.entities.Position;
import com.leaders.gamelogic.entities.TransformedState;
import com.leaders.gamelogic.enums.CharacterMotionType;
import com.leaders.gamelogic.interactions.InteractionTarget;
import com.leaders.gamelogic.queries.BoardQuery;
import com.leaders.puzzlelogic.entities.CustomPuzzleSave;
import com.leaders.puzzlelogic.enums.PuzzleDifficulty;
import com.leaders.puzzlelogic.search.PuzzleSortMode;
import com.leaders.puzzlelogic.serializers.SerializationContext;
import com.leaders.puzzlelogic.serializers.entities.GameHistorySerializer;
import com.leaders.puzzlelogic.utilities.PuzzleEditionUtils;
import com.leaders.app.views.portrait.PortraitView;
import com.leaders.app.views.puzzle.CharacterEditorView;
import com.leaders.app.views.character.CharacterNotificationView;
import com.leaders.app.views.character.CharacterView;
import com.leaders.app.views.board.PuzzleEditorBoardView;
import com.leaders.gamelogic.entities.Character;
import com.leaders.gamelogic.enums.CharacterCard;
import com.leaders.gamelogic.enums.CharacterType;
import com.leaders.gamelogic.enums.TeamColor;
import com.leaders.gamelogic.factories.GameFactory;
import com.leaders.puzzlelogic.utilities.solver.PuzzleSolverUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public final class PuzzleEditorActivity extends BaseActivity {
    private enum EditorState {
        Default,
        AddingCharacter,
        EditingCharacter,
        Animating
    }

    private enum PuzzleCreationAction {
        Save,
        Play,
        SearchForSolution,
        ImportCode,
        ExportCode,
        DisplayCellPositions;

        private int getIconResId() {
            switch (this) {
                case Save: return R.drawable.icon_save;
                case Play: return R.drawable.icon_arrow_head;
                case SearchForSolution: return R.drawable.icon_search;
                case ImportCode: return R.drawable.icon_import;
                case ExportCode: return R.drawable.icon_export;
                case DisplayCellPositions: return R.drawable.icon_position;
                default: throw new IllegalStateException("No icon found for puzzle action: " + this);
            }
        }

        private int getTextResId() {
            switch (this) {
                case Save: return R.string.save;
                case Play: return R.string.play;
                case SearchForSolution: return R.string.search_for_solutions;
                case ImportCode: return R.string.import_puzzle;
                case ExportCode: return R.string.export_puzzle;
                case DisplayCellPositions: return R.string.board_coordinates;
                default: throw new IllegalStateException("No text found for puzzle action: " + this);
            }
        }

        private View.OnClickListener getOnClickListener(@NonNull PuzzleEditorActivity activity) {
            switch (this) {
                case Save: return activity::btnSaveClick;
                case Play: return activity::btnPlayClick;
                case SearchForSolution: return activity::btnSearchForSolutionsClick;
                case ImportCode: return activity::btnImportClick;
                case ExportCode: return activity::btnExportClick;
                case DisplayCellPositions: return activity::btnDisplayCellPosition;
                default: throw new IllegalStateException("No click listener found for puzzle action: " + this);
            }
        }
    }

    private static final String LOG_TAG = "PuzzleEditorActivity";

    // Saved instance state keys
    private static final String STATE_PUZZLE_INDEX = "PUZZLE_EDITOR.PUZZLE_INDEX";
    private static final String STATE_CELL_POSITIONS = "PUZZLE_EDITOR.CELL_POSITIONS";

    // Snapshot keys
    private static final String SNAPSHOT_INITIAL = "INITIAL";
    private static final String SNAPSHOT_CURRENT = "CURRENT";

    private View vwDialogBg;
    private MaterialButton btnPuzzleActions;
    private ActionsMenuView amvPuzzleActions;
    private PuzzleDetailsView pdvSave;

    private CharacterNotificationView cnvCardInfo;
    private PuzzleEditorBoardView bdvBoard;
    private CharacterEditorView cevCharacterEditor;

    private Settings settings;

    private Game initialGame;
    private Game game;

    private EditorState editorState;
    private List<CustomPuzzleSave> puzzleSaves;
    private CustomPuzzleSave puzzleSave;
    private PlayableCharacter selectedBoardCharacter;

    protected void initViews() {
        super.initViews();

        cnvCardInfo = findViewById(R.id.cnvCardInfo_actPuzzleEditor);
        bdvBoard = findViewById(R.id.bdvBoard_actPuzzleEditor);
        cevCharacterEditor = findViewById(R.id.cevCharacterEditor_actPuzzleEditor);

        vwDialogBg = findViewById(R.id.vwDialogBg_actPuzzleEditor);
        btnPuzzleActions = findViewById(R.id.btnPuzzleActions_actPuzzleEditor);
        amvPuzzleActions = findViewById(R.id.amvPuzzleActions_actPuzzleEditor);
        for (PuzzleCreationAction action : PuzzleCreationAction.values()) {
            amvPuzzleActions.addActionButton(action.getIconResId(), action.getTextResId(),
                    action.ordinal(), action.getOnClickListener(this));
        }
        pdvSave = findViewById(R.id.pdvSave_actPuzzleEditor);
        ViewCompat.setOnApplyWindowInsetsListener(pdvSave, (v, insets) -> {
            Insets imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime());
            pdvSave.setTranslationY(-imeInsets.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(pdvSave);
    }

    @Override
    protected void initListeners() {
        super.initListeners();

        // Puzzle actions listeners
        btnPuzzleActions.setOnClickListener(v ->
                setActionsMenuVisible(amvPuzzleActions.getVisibility() != View.VISIBLE));
        vwDialogBg.setOnClickListener(this::vwDialogBgClick);

        // Save dialog listeners
        pdvSave.setOnBtnSaveClick(this::onSaveConfirmClick);
        pdvSave.setOnBtnCancelClick(this::onSaveCancelClick);

        // Non interactive element listeners
        findViewById(R.id.clyMain_actPuzzleEditor).setOnClickListener(this::onNonInteractiveElementClick);
        cevCharacterEditor.setOnClickListener(this::onNonInteractiveElementClick);
        cevCharacterEditor.setOnPortraitsScrollViewClick(this::onNonInteractiveElementClick);

        // Board element listeners
        bdvBoard.setOnCellClickListener(this::onBoardCellClick);
        bdvBoard.setOnCharacterDisplayClickListener(this::onBoardCharacterClick);
        bdvBoard.setOnCharacterLongClickListener(this::onCharacterLongClick);

        // Character editor listeners
        cevCharacterEditor.setOnCardPortraitClick(this::onCardPortraitClick);
        cevCharacterEditor.setOnCardPortraitLongClick(this::onCardPortraitLongClick);
        cevCharacterEditor.setOnSwitchColorClick(this::onSwitchColorClick);
        cevCharacterEditor.setOnRemoveClick(this::onRemoveClick);

        cnvCardInfo.setOnClickListener(v -> cnvCardInfo.hide());
    }

    @Override
    protected void initDatas() {
        super.initDatas();

        settings = ((LeadersApplication) getApplication()).getSettings();
        cnvCardInfo.setCharacterSkins(settings.getCharacterSkins());

        try {
            puzzleSaves = JsonUtils.loadCustomPuzzles(this);
        } catch (JsonUtils.CorruptedFileException e) {
            CorruptedDataDialog.show(this,
                    this::recreate,
                    () -> {
                        JsonUtils.discardCorruptedFile(this, e);
                        doOnBackPressed();
                    },
                    this::doOnBackPressed);
            // The rest of initDatas needs puzzleSaves
            return;
        }

        // When editing an existing puzzle, its index within customPuzzleSaves is sent through the intent
        Intent intent = getIntent();
        int puzzleIdx = intent.getIntExtra(ExtraUtils.EXTRA_PUZZLE_INDEX, -1);

        Bundle savedState = getSavedState();
        if (savedState != null) {
            // The puzzle may have been saved since the intent was created (new puzzle getting an index)
            puzzleIdx = savedState.getInt(STATE_PUZZLE_INDEX, puzzleIdx);
            bdvBoard.setCellPositionVisible(savedState.getBoolean(STATE_CELL_POSITIONS, false));
            updateCellPositionIcon();
        }

        // We load the current state of the board using the puzzle save game history
        puzzleSave = puzzleIdx != -1 ? puzzleSaves.get(puzzleIdx) : null;

        // If puzzle datas were received, we use them directly
        String puzzleDatas = getIntent().getStringExtra(ExtraUtils.EXTRA_PUZZLE_DATAS);
        GameHistory puzzleGameHistory;
        if (puzzleDatas != null && !puzzleDatas.isEmpty()) {
            try {
                JSONObject joGameHistory = new JSONObject(puzzleDatas);
                GameHistorySerializer serializer = new GameHistorySerializer();
                puzzleGameHistory = serializer.getFromJson(joGameHistory, new SerializationContext());
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
        } else {
            // Without explicit puzzle datas, we try to use the datas within the puzzle save
            puzzleGameHistory = puzzleSave != null ?
                    puzzleSave.getPuzzleGameHistory() : PuzzleEditionUtils.getDefaultHistory();
        }

        // The board must be laid out before being loaded
        bdvBoard.post(() -> {
            applyBoardFit();
            loadInitialPuzzle(puzzleGameHistory);
        });
    }

    @Override
    protected boolean supportsSnapshot() {
        return true;
    }

    @Nullable
    @Override
    protected JSONObject createSnapshot() throws JSONException {
        // Nothing to save until a puzzle has been loaded on the board
        if (initialGame == null || game == null) {
            return null;
        }

        // Both games are needed: the initial one is the reference of "hasPuzzleBeenEdited"
        GameHistorySerializer serializer = new GameHistorySerializer();
        JSONObject joSnapshot = new JSONObject();
        joSnapshot.put(SNAPSHOT_INITIAL, serializer.getAsJson(PuzzleEditionUtils.getDefaultHistory(initialGame)));
        joSnapshot.put(SNAPSHOT_CURRENT, serializer.getAsJson(PuzzleEditionUtils.getDefaultHistory(game)));
        return joSnapshot;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        if (puzzleSaves != null && puzzleSave != null) {
            int puzzleIdx = puzzleSaves.indexOf(puzzleSave);
            if (puzzleIdx != -1) {
                outState.putInt(STATE_PUZZLE_INDEX, puzzleIdx);
            }
        }
        outState.putBoolean(STATE_CELL_POSITIONS, bdvBoard.isCellPositionVisible());
    }

    @Override
    protected int getLayoutResId() {
        return R.layout.activity_puzzle_editor;
    }

    @Override
    protected int getRootGuidelineResId() {
        return R.id.gdlRoot_actPuzzleEditor;
    }

    @NonNull
    @Override
    protected Integer getBtnBackResId() {
        return R.id.btnBack_actPuzzleEditor;
    }

    @Override
    protected boolean isImmersiveActivity() {
        return true;
    }

    @Override
    protected boolean overrideOnBackPressed() {
        return true;
    }

    @Override
    protected boolean askForConfirmationBeforeFinish() {
        return true;
    }

    @NonNull
    @Override
    public ActivityType getActivityType() {
        return ActivityType.PuzzleEditor;
    }

    @Override
    protected void doOnBackPressed() {
        if (hasPuzzleBeenEdited()) {
            AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.alert_dialog_theme);
            builder.setTitle(R.string.unsaved_puzzle_changes);
            builder.setMessage(R.string.go_back_to_puzzle_menu);
            builder.setPositiveButton(R.string.yes, (dialog, which) -> goBackToPuzzlesMenuActivity());
            builder.setNegativeButton(R.string.no, null);
            builder.show();
        } else {
            goBackToPuzzlesMenuActivity();
        }
    }

    private void goBackToPuzzlesMenuActivity() {
        goToActivity(ActivityType.PuzzleMenu, ActivityTransitionType.SlideLeft);
    }

    private boolean hasPuzzleBeenEdited() {
        return !PuzzleExportUtils.getLbeUrl(initialGame).equals(PuzzleExportUtils.getLbeUrl(game));
    }

    /**
     * Loads the puzzle being edited when the activity was destroyed by the system if there is one,
     * the given history otherwise.
     */
    private void loadInitialPuzzle(@NonNull GameHistory defaultHistory) {
        JSONObject joSnapshot = loadSnapshot();
        if (joSnapshot != null) {
            GameHistory initialHistory;
            GameHistory currentHistory;
            try {
                GameHistorySerializer serializer = new GameHistorySerializer();
                initialHistory = serializer.getFromJson(
                        joSnapshot.getJSONObject(SNAPSHOT_INITIAL), new SerializationContext());
                currentHistory = serializer.getFromJson(
                        joSnapshot.getJSONObject(SNAPSHOT_CURRENT), new SerializationContext());
            } catch (JSONException | RuntimeException e) {
                Log.w(LOG_TAG, "Unusable puzzle snapshot, it is discarded", e);
                discardSnapshot();
                loadPuzzleFromHistory(defaultHistory);
                return;
            }
            loadPuzzleFromHistories(initialHistory, currentHistory);
        } else {
            loadPuzzleFromHistory(defaultHistory);
        }
    }

    private void loadPuzzleFromHistory(@NonNull GameHistory gameHistory) {
        loadPuzzleFromHistories(gameHistory, gameHistory);
    }

    private void loadPuzzleFromHistories(@NonNull GameHistory initialHistory,
                                         @NonNull GameHistory currentHistory) {
        initialGame = GameFactory.create(initialHistory);
        game = (currentHistory == initialHistory) ? new Game(initialGame) : GameFactory.create(currentHistory);
        bdvBoard.setBoard(game.getBoard());
        applyDefaultEditorState();
    }

    private void applyBoardFit() {
        View main = findViewById(R.id.clyMain_actPuzzleEditor);
        float d = getResources().getDisplayMetrics().density;

        int top = findViewById(R.id.prvRules_actPuzzleEditor).getBottom();
        int bottom = main.getHeight() - getResources().getDimensionPixelSize(R.dimen.default_bottom_margin);
        int fullWidth = main.getWidth() - Math.round(16 * d);
        if (fullWidth <= 0 || bottom <= top) {
            return;
        }

        int editorMin = cevCharacterEditor.computeMinHeight(fullWidth, BoardFitUtils.MIN_VISIBLE_PORTRAIT_ROWS);
        int fixed = Math.round(16 * d) + editorMin;

        int width = BoardFitUtils.computeBoardWidth(bottom - top, fixed, BoardView.HEIGHT_TO_WIDTH_RATIO, fullWidth);

        ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) bdvBoard.getLayoutParams();
        params.width = width > 0 ? width : ConstraintLayout.LayoutParams.MATCH_CONSTRAINT;
        bdvBoard.setLayoutParams(params);
    }

    //region INTERACTION METHODS

    private void applyDefaultEditorState() {
        selectedBoardCharacter = null;
        bdvBoard.clearCharacterSelection();

        updateTransformStates();

        bdvBoard.clearTargets();
        bdvBoard.applyCharacterTargets(game.getBoard());
        bdvBoard.updateTransformedDisplays(GameContext.getCurrentTransformedCharacters(game));

        cevCharacterEditor.startSelectCardMode();

        editorState = EditorState.Default;
    }

    private void untransformExistingCharacter() {
        List<TransformedState> states = game.getTransformedCharacterStates();
        if (states.size() > 1) {
            throw new IllegalStateException("Cannot untransform character: single transformed character expected");
        }
        if (states.isEmpty()) {
            return;
        }

        TransformedState state = states.get(0);
        BoardQuery.getCellByCharacterId(game.getBoard(), state.getCharacterId())
                .setCharacter(state.getCharacterBefore());
        game.removeTransformedState(state.getCharacterId());
    }

    private void updateTransformStates() {
        Set<UUID> transformedCharacterIds = game.getTransformedCharacterIds();
        if (transformedCharacterIds.size() > 1) {
            throw new IllegalStateException("Only one transformation per board is authorized");
        }

        for (UUID characterId : transformedCharacterIds) {
            Character currentCharacter;
            try {
                currentCharacter = getNonNullTransformedCharacter(characterId);
            } catch (NoSuchElementException e) {
                game.removeTransformedState(characterId);
                continue;
            }

            TransformedState state = getNonNullTransformedState(characterId);
            Character transformedCharacter = state.getCharacterAfter();
            if (currentCharacter.getCharacterType() != transformedCharacter.getCharacterType()) {
                game.removeTransformedState(characterId);
                continue;
            }

            if (currentCharacter.getTeamColor() != transformedCharacter.getTeamColor()) {
                game.removeTransformedState(characterId);

                game.addTransformedState(state.getCharacterBefore(), currentCharacter);
            }
        }
    }

    @NonNull
    private Character getNonNullTransformedCharacter(@NonNull UUID characterId) {
        return Objects.requireNonNull(
                BoardQuery.getCellByCharacterId(game.getBoard(), characterId).getCharacter(),
                "Character not found by id"
        );
    }

    @NonNull
    private TransformedState getNonNullTransformedState(@NonNull UUID characterId) {
        return Objects.requireNonNull(
                game.getTransformedState(characterId),
                "Transform state not found by id"
        );
    }

    private void addNewCharacter(@NonNull Position position) {
        editorState = EditorState.Animating;

        Character character = cevCharacterEditor.getSelectedNewCharacter();
        if (character == null) {
            throw new IllegalStateException("A new character must be selected to be added to the board");
        }

        CharacterActionMotion actionMotion = new CharacterActionMotion(
                CharacterMotionType.Add,
                List.of(new CharacterActionTarget(character, null, position))
        );

        new CharacterActionAnimator(AnimationSpeed.Normal, settings.getCharacterSkins())
                .animate(bdvBoard, actionMotion, () -> {
                    game.getBoard().getCell(position).setCharacter(character);

                    // If there are still characters to add, we continue in AddingCharacter mode
                    cevCharacterEditor.removeNewCharactersMatching(
                            character.getTeamColor().getOpposite(),
                            character.getCharacterType()
                    );
                    if (cevCharacterEditor.hasCharactersToAdd()) {
                        bdvBoard.applyCellTargets();
                        bdvBoard.applyCharacterTargets(game.getBoard());
                        editorState = EditorState.AddingCharacter;
                    } else {
                        applyDefaultEditorState();
                    }
                });
    }

    private void replaceByNewCharacter(@NonNull PlayableCharacter destCharacter) {
        editorState = EditorState.Animating;

        Character character = cevCharacterEditor.getSelectedNewCharacter();
        if (character == null) {
            throw new IllegalStateException("A new character must be selected to be added to the board");
        }

        List<CharacterActionMotion> motions = new ArrayList<>();

        if (CharacterTypeUtils.canTransformInto(character.getCharacterType())) {
            CharacterActionMotion untransformMotion = getUntransformMotion(character.getId());
            if (untransformMotion != null) {
                motions.add(untransformMotion);
            }
        }

        motions.add(new CharacterActionMotion(CharacterMotionType.Transform, List.of(
                new CharacterActionTarget(destCharacter.getCharacter(), destCharacter.getPosition(), null),
                new CharacterActionTarget(character, null, destCharacter.getPosition())
        )));

        new CharacterActionAnimator(AnimationSpeed.Normal, settings.getCharacterSkins())
                .animate(bdvBoard, motions, () -> doOnCharacterReplaced(character, destCharacter));
    }

    @Nullable
    private CharacterActionMotion getUntransformMotion(@NonNull UUID newCharacterId) {
        UUID transformedCharacterId = game.getTransformedCharacterIds().stream().findFirst().orElse(null);
        if (transformedCharacterId == null || newCharacterId.equals(transformedCharacterId)) {
            return null;
        }

        Position characterPos = BoardQuery.getCellByCharacterId(game.getBoard(), transformedCharacterId).getPosition();
        TransformedState state = getNonNullTransformedState(transformedCharacterId);

        return new CharacterActionMotion(CharacterMotionType.Untransform, List.of(
                new CharacterActionTarget(state.getCharacterAfter(), characterPos, null),
                new CharacterActionTarget(state.getCharacterBefore(), null, characterPos)
        ));
    }

    private void doOnCharacterReplaced(@NonNull Character newCharacter,
                                       @NonNull PlayableCharacter targetedPlayableCharacter) {
        Character destCharacter = targetedPlayableCharacter.getCharacter();

        Character transformedCharacter = null;
        if (CharacterTypeUtils.canTransformInto(newCharacter.getCharacterType())) {
            // There can only be one transformed character per board
            untransformExistingCharacter();

            transformedCharacter = Character.transform(
                    destCharacter, newCharacter.getCharacterType(), newCharacter.getTeamColor()
            );
            game.addTransformedState(destCharacter, transformedCharacter);
        }

        game.getBoard().getCell(targetedPlayableCharacter.getPosition()).setCharacter(
                transformedCharacter == null ? newCharacter : transformedCharacter
        );
        applyDefaultEditorState();
    }

    private void moveCharacter(@NonNull Position position) {
        editorState = EditorState.Animating;

        CharacterActionMotion actionMotion = new CharacterActionMotion(
                CharacterMotionType.Move,
                List.of(new CharacterActionTarget(
                        selectedBoardCharacter.getCharacter(),
                        selectedBoardCharacter.getPosition(),
                        position
                ))
        );

        new CharacterActionAnimator(AnimationSpeed.Normal, settings.getCharacterSkins())
                .animate(bdvBoard, actionMotion, () -> {
                    game.getBoard().getCell(selectedBoardCharacter.getPosition()).setCharacter(null);
                    game.getBoard().getCell(position).setCharacter(selectedBoardCharacter.getCharacter());
                    applyDefaultEditorState();
                });
    }

    private void swapCharacters(@NonNull PlayableCharacter destCharacter) {
        editorState = EditorState.Animating;

        CharacterActionMotion actionMotion = new CharacterActionMotion(
                CharacterMotionType.Swap,
                List.of(new CharacterActionTarget(selectedBoardCharacter.getCharacter(),
                                selectedBoardCharacter.getPosition(),
                                destCharacter.getPosition()),
                        new CharacterActionTarget(destCharacter.getCharacter(),
                                destCharacter.getPosition(),
                                selectedBoardCharacter.getPosition())
                )
        );

        new CharacterActionAnimator(AnimationSpeed.Normal, settings.getCharacterSkins())
                .animate(bdvBoard, actionMotion, () -> {
                    game.getBoard().getCell(selectedBoardCharacter.getPosition()).setCharacter(destCharacter.getCharacter());
                    game.getBoard().getCell(destCharacter.getPosition()).setCharacter(selectedBoardCharacter.getCharacter());
                    applyDefaultEditorState();
                });
    }

    private void switchCharacterColor() {
        editorState = EditorState.Animating;

        Character character = selectedBoardCharacter.getCharacter();
        CharacterType characterType = character.getCharacterType();
        CharacterCard characterCard = characterType.getCharacterCard();
        TeamColor teamColor = character.getTeamColor().getOpposite();
        Position position = selectedBoardCharacter.getPosition();

        // Leaders and some characters are restricted to one per team.
        // When the user switches the color of one of them, we must switch the color of the other
        Cell otherCharacterCell = null;
        if (characterCard.isLeader()) {
            Cell leaderCell = BoardQuery.findLeaderCell(game.getBoard(), teamColor);
            if (leaderCell != null) {
                otherCharacterCell = leaderCell;
            }
        }
        if (PuzzleEditionUtils.isCardRestrictedToOnePerTeam(characterCard)) {
            List<Cell> otherCharacterCells = BoardQuery.findCharacterCells(game.getBoard(), teamColor, characterType);
            if (!otherCharacterCells.isEmpty()) {
                otherCharacterCell = otherCharacterCells.get(0);
            }
        }

        AtomicInteger remaining = new AtomicInteger(otherCharacterCell != null ? 2 : 1);
        Runnable onAnimationEnd = () -> {
            if (remaining.decrementAndGet() == 0) {
                applyDefaultEditorState();
            }
        };

        animateSwitchTeamColor(character, position, teamColor, true, onAnimationEnd);
        if (otherCharacterCell != null) {
            animateSwitchTeamColor(otherCharacterCell.getCharacter(),
                    otherCharacterCell.getPosition(),
                    teamColor.getOpposite(), false, onAnimationEnd);
        }
    }

    private void animateSwitchTeamColor(@NonNull Character character, @NonNull Position position,
                                        @NonNull TeamColor newTeamColor, boolean cleaHighlight,
                                        @NonNull Runnable onAnimationEnd) {
        CharacterDisplay characterDisplay = bdvBoard.getCharacterDisplay(position);

        if (cleaHighlight) {
            characterDisplay.stopHighlightAnimation();
            characterDisplay.setIsHighlighted(false, true);
        }

        CharacterType characterType = character.getCharacterType();

        int duration = (int) (200 * settings.getAnimationSpeed().getMultiplier());
        characterDisplay.getCharacterView().animateSetCharacter(
                characterType,
                settings.getCharacterSkin(characterType),
                newTeamColor,
                duration, () -> {
                    game.getBoard().getCell(position).setCharacter(Character.transform(character, characterType, newTeamColor));
                    onAnimationEnd.run();
                });
    }

    private void removeCharacter() {
        editorState = EditorState.Animating;

        Character character = selectedBoardCharacter.getCharacter();
        Position position = selectedBoardCharacter.getPosition();

        CharacterActionMotion actionMotion = new CharacterActionMotion(
                CharacterMotionType.Remove,
                List.of(new CharacterActionTarget(character, position, null))
        );

        new CharacterActionAnimator(AnimationSpeed.Normal, settings.getCharacterSkins())
                .animate(bdvBoard, actionMotion, () -> {
                    game.getBoard().getCell(position).setCharacter(null);
                    applyDefaultEditorState();
                });
    }

    //endregion

    //region LISTENER METHODS

    private void onCardPortraitClick(View v) {
        if (editorState != EditorState.Default) {
            if (editorState != EditorState.Animating) {
                applyDefaultEditorState();
            }
            return;
        }

        // Some characters addition are restricted must be prevented here
        CharacterCard portraitCard = ((PortraitView) v).getPortraitCard();
        List<TeamColor> addableColors = new ArrayList<>();
        String errors = PuzzleEditionUtils.getCardAdditionErrors(this, game.getBoard(), portraitCard, addableColors);
        if (!errors.isEmpty()) {
            Toast.makeText(this, errors, Toast.LENGTH_SHORT).show();
            return;
        }

        editorState = EditorState.AddingCharacter;
        bdvBoard.clearTargets();

        ArrayList<Character> addableCharacters = new ArrayList<>();
        // We add every character linked with the portrait card in every color available
        for (TeamColor teamColor : addableColors) {
            for (CharacterType characterType : CharacterType.getCharacterTypesMatchingCard(portraitCard)) {
                Character token = Character.create(characterType, teamColor);
                addableCharacters.add(token);
            }
        }

        cevCharacterEditor.startAddCardCharactersMode(
                addableCharacters,
                bdvBoard.getCharacterDisplaySize(),
                this::onNewCharacterClick,
                this::onNewCharacterLongClick
        );

        bdvBoard.applyCellTargets();
        bdvBoard.applyCharacterTargets(game.getBoard());
    }

    private boolean onCardPortraitLongClick(View v) {
        cnvCardInfo.toggle(((PortraitView) v).getPortraitCard(), null);
        return true;
    }

    private void onNewCharacterClick(View v) {
        cevCharacterEditor.selectNewCharacter((CharacterView) v);
    }

    private boolean onNewCharacterLongClick(View v) {
        cnvCardInfo.toggle(((CharacterView) v).getCharacterType(), null);
        return true;
    }

    private boolean onCharacterLongClick(@NonNull CharacterDisplay characterDisplay) {
        cnvCardInfo.toggle(characterDisplay.getCharacterType(), characterDisplay.getTransformedCharacterType());
        return true;
    }

    private void onSwitchColorClick(View v) {
        if (editorState == EditorState.AddingCharacter) {
            return;
        }

        switchCharacterColor();
    }

    private void onRemoveClick(View v) {
        if (editorState == EditorState.AddingCharacter) {
            return;
        }

        removeCharacter();
    }

    private void onBoardCellClick(View v) {
        if (editorState == EditorState.Default || editorState == EditorState.Animating) {
            return;
        }

        InteractionTarget target = Objects.requireNonNull(((CellView) v).getTarget(),
                "Target missing on cell click in state: " + editorState);
        Position position = Objects.requireNonNull(target.getChosenPosition(), "Invalid cell target : position missing");

        if (selectedBoardCharacter != null) {
            moveCharacter(position);
        } else {
            addNewCharacter(position);
        }
    }

    private void onBoardCharacterClick(@NonNull CharacterDisplay characterDisplay) {
        if (editorState == EditorState.Animating) {
            return;
        }

        InteractionTarget target = Objects.requireNonNull(characterDisplay.getCharacterView().getTarget(),
                "Target missing on character click in state: " + editorState);
        PlayableCharacter playableCharacter = Objects.requireNonNull(target.getChosenPlayableCharacter(),
                "Invalid character target : playable character missing");


        if (editorState != EditorState.Default) {
            if (selectedBoardCharacter == null) {
                replaceByNewCharacter(playableCharacter);
            } else if (!selectedBoardCharacter.getPosition().equals(playableCharacter.getPosition())) {
                swapCharacters(playableCharacter);
            } else {
                applyDefaultEditorState();
            }
        } else {
            editorState = EditorState.EditingCharacter;
            bdvBoard.clearTargets();

            selectedBoardCharacter = playableCharacter;
            bdvBoard.selectCharacterAt(selectedBoardCharacter.getPosition());

            cevCharacterEditor.startEditCharacterMode(selectedBoardCharacter.getCharacter());
            bdvBoard.applyCellTargets();
            bdvBoard.applyCharacterTargets(game.getBoard());
        }
    }

    private void onNonInteractiveElementClick(View v) {
        if (editorState != EditorState.Default && editorState != EditorState.Animating) {
            applyDefaultEditorState();
        }
    }

    // endregion


    //region PUZZLE ACTIONS LISTENER METHODS

    private boolean checkPuzzleValidity() {
        String validityErrors = PuzzleEditionUtils.getPuzzleValidityErrors(this, game);

        boolean isValid = validityErrors.isEmpty();
        if (!isValid) {
            new AlertDialog.Builder(this, R.style.alert_dialog_theme)
                    .setTitle(R.string.invalid_puzzle)
                    .setMessage(validityErrors)
                    .setPositiveButton(R.string.ok, null)
                    .show();
            setActionsMenuVisible(false);
        }
        return isValid;
    }

    private void btnSaveClick(View v) {
        if (checkPuzzleValidity()) {
            amvPuzzleActions.setVisibility(View.GONE);
            applyDefaultEditorState();
            openSavePuzzleDialog();
        }
    }

    private void btnPlayClick(View v) {
        if (!checkPuzzleValidity()) {
            return;
        }

        Intent intent = ActivityType.PuzzlePlayer.getIntent(this);

        intent.putExtra(ExtraUtils.EXTRA_PUZZLE_SOURCE, PuzzleSource.Editor.name());
        intent.putExtra(ExtraUtils.EXTRA_PUZZLE_INDEX, puzzleSaves.indexOf(puzzleSave));

        GameHistorySerializer serializer = new GameHistorySerializer();
        try {
            GameHistory gameHistory = PuzzleEditionUtils.getDefaultHistory(game);
            intent.putExtra(ExtraUtils.EXTRA_PUZZLE_DATAS, serializer.getAsJson(gameHistory).toString());
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }

        goToActivity(intent);
    }

    private void btnSearchForSolutionsClick(View v) {
        List<Cell> playerCharacterCells = BoardQuery.findCharacterCells(game.getBoard(),
                PuzzleEditionUtils.getPuzzlePlayerTeamColor(), null);
        if (playerCharacterCells.size() >= PuzzleSolverUtils.MAX_PLAYER_CHARACTER_COUNT) {
            new AlertDialog.Builder(this, R.style.alert_dialog_theme)
                    .setTitle(R.string.solution_search_not_recommended)
                    .setMessage(String.format(getString(R.string.search_with_x_characters_can_take_a_long_time),
                            PuzzleSolverUtils.MAX_PLAYER_CHARACTER_COUNT))
                    .setPositiveButton(R.string.proceed, (dialog, which) -> searchForSolution())
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } else {
            searchForSolution();
        }

        setActionsMenuVisible(false);
    }

    private void searchForSolution() {
        if (!checkPuzzleValidity()) {
            return;
        }

        Intent intent = ActivityType.PuzzleSolver.getIntent(this);
        intent.putExtra(ExtraUtils.EXTRA_PUZZLE_INDEX, puzzleSaves.indexOf(puzzleSave));
        GameHistorySerializer serializer = new GameHistorySerializer();
        GameHistory gameHistory = PuzzleEditionUtils.getDefaultHistory(game);
        try {
            intent.putExtra(ExtraUtils.EXTRA_PUZZLE_DATAS, serializer.getAsJson(gameHistory).toString());
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
        goToActivity(intent);
    }

    private void btnImportClick(View v) {
        PuzzleImportUtils.ImportResult result = PuzzleImportUtils.importPuzzlesFromClipboard(this, true);
        if (result.puzzles.isEmpty()) {
            setActionsMenuVisible(false);
            return;
        }

        // Only the first puzzle history is taken into account during an import from the editor
        GameHistory gameHistory = result.puzzles.get(0).history;
        loadPuzzleFromHistory(gameHistory);

        setActionsMenuVisible(false);
    }

    private void btnExportClick(View v) {
        if (!checkPuzzleValidity()) {
            return;
        }

        PuzzleExportUtils.exportAsTextIntent(this, PuzzleExportUtils.getLbeUrl(game));
        applyDefaultEditorState();

        setActionsMenuVisible(false);
    }

    private void btnDisplayCellPosition(View v) {
        bdvBoard.setCellPositionVisible(!bdvBoard.isCellPositionVisible());
        updateCellPositionIcon();

        setActionsMenuVisible(false);
    }

    private void updateCellPositionIcon() {
        amvPuzzleActions.setButtonIcon(
                PuzzleCreationAction.DisplayCellPositions.ordinal(),
                bdvBoard.isCellPositionVisible() ? R.drawable.icon_position_off : R.drawable.icon_position
        );
    }

    private void vwDialogBgClick(View v) {
        if (amvPuzzleActions.getVisibility() == View.VISIBLE) {
            setActionsMenuVisible(false);
        } else if (pdvSave.getVisibility() == View.VISIBLE) {
            setSaveDialogVisible(false);
        } else {
            vwDialogBg.setVisibility(View.GONE);
        }
    }

    private void setActionsMenuVisible(boolean visible) {
        amvPuzzleActions.setVisibility(visible ? View.VISIBLE : View.GONE);
        vwDialogBg.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    //endregion

    //region SAVE DIALOG LISTENER METHODS

    private void openSavePuzzleDialog() {
        // In case the user overwrite the default value and want them back,
        // we apply them every time the save form is reopened
        pdvSave.setDefaultPuzzleName(puzzleSave != null ? puzzleSave.getName() : "");
        pdvSave.setDefaultPuzzleAuthor(puzzleSave != null ? puzzleSave.getAuthor() : settings.getUserName());
        pdvSave.setPuzzleDifficulty(puzzleSave != null ? puzzleSave.getDifficulty() : PuzzleDifficulty.Medium);
        setSaveDialogVisible(true);
    }

    private void onSaveCancelClick(View v) {
        setSaveDialogVisible(false);
    }

    private void onSaveConfirmClick(View v) {
        String puzzleName = pdvSave.getPuzzleName();
        // We don't allow a puzzle to be saved without a name
        if (puzzleName.isEmpty()) {
            Toast.makeText(this, R.string.puzzle_name_is_mandatory, Toast.LENGTH_SHORT).show();
            return;
        }

        GameHistory gameHistory = PuzzleEditionUtils.getDefaultHistory(game);
        if (puzzleSave == null) {
            puzzleSave = CustomPuzzleSave.getDefault(gameHistory);
            puzzleSaves.add(puzzleSave);
        } else {
            puzzleSave.updatePuzzleGameHistory(gameHistory);
            puzzleSave.setSolved(false);
        }
        puzzleSave.setName(puzzleName);
        puzzleSave.setAuthor(pdvSave.getPuzzleAuthor());
        puzzleSave.setDifficulty(pdvSave.getPuzzleDifficulty());

        puzzleSaves.sort(PuzzleSortMode.DIFFICULTY_ASC.getComparator());
        JsonUtils.saveCustomPuzzles(this, puzzleSaves);
        Toast.makeText(this, R.string.puzzle_saved, Toast.LENGTH_SHORT).show();

        loadPuzzleFromHistory(gameHistory);

        setSaveDialogVisible(false);
    }

    private void setSaveDialogVisible(boolean visible) {
        pdvSave.setVisibility(visible ? View.VISIBLE : View.GONE);
        cevCharacterEditor.setVisibility(visible ? View.GONE : View.VISIBLE);
        vwDialogBg.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) {
            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                    .hide(WindowInsetsCompat.Type.ime());
        }
    }

    //endregion
}