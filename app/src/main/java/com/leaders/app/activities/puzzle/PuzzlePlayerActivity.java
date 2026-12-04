package com.leaders.app.activities.puzzle;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.leaders.R;
import com.leaders.app.activities.PlayableActivity;
import com.leaders.app.controllers.GameController;
import com.leaders.app.entities.CharacterSkins;
import com.leaders.app.entities.CorruptedDataDialog;
import com.leaders.app.entities.LeadersApplication;
import com.leaders.app.entities.PuzzleSearchPreferences;
import com.leaders.app.entities.Settings;
import com.leaders.app.enums.ActivityTransitionType;
import com.leaders.app.enums.ActivityType;
import com.leaders.app.enums.AnimationSpeed;
import com.leaders.app.enums.EndGameType;
import com.leaders.app.enums.PuzzleSource;
import com.leaders.app.utilities.ExtraUtils;
import com.leaders.app.utilities.HelpUtils;
import com.leaders.app.utilities.JsonUtils;
import com.leaders.app.views.ActionsMenuView;
import com.leaders.app.views.character.HighlightView;
import com.leaders.app.views.puzzle.NemesisBlockerView;
import com.leaders.app.views.puzzle.PuzzleDifficultyView;
import com.leaders.app.views.puzzle.PuzzleRulesView;
import com.leaders.app.views.settings.AnimationSpeedView;
import com.leaders.gamelogic.actions.CharacterActionMotion;
import com.leaders.gamelogic.entities.GameContext;
import com.leaders.gamelogic.entities.GameHistory;
import com.leaders.gamelogic.entities.GamePhase;
import com.leaders.gamelogic.entities.Player;
import com.leaders.gamelogic.enums.TeamColor;
import com.leaders.gamelogic.interactions.InteractionFeedback;
import com.leaders.gamelogic.interactions.InteractionRequest;
import com.leaders.gamelogic.interactions.InteractionTarget;
import com.leaders.gamelogic.queries.GameHistoryQuery;
import com.leaders.puzzlelogic.entities.CustomPuzzleSave;
import com.leaders.puzzlelogic.entities.OfficialPuzzleSave;
import com.leaders.puzzlelogic.entities.PuzzleSave;
import com.leaders.puzzlelogic.entities.blocker.NemesisBlocker;
import com.leaders.puzzlelogic.entities.blocker.NemesisBlockerCallback;
import com.leaders.puzzlelogic.entities.blocker.NemesisMoves;
import com.leaders.puzzlelogic.enums.PuzzleCategory;
import com.leaders.puzzlelogic.search.PuzzleSaveFilters;
import com.leaders.puzzlelogic.search.PuzzleSortMode;
import com.leaders.puzzlelogic.serializers.SerializationContext;
import com.leaders.puzzlelogic.serializers.entities.GameHistorySerializer;
import com.leaders.puzzlelogic.utilities.PuzzleEditionUtils;
import com.leaders.puzzlelogic.utilities.SniperEvasionUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public final class PuzzlePlayerActivity extends PlayableActivity implements NemesisBlockerCallback {
    /** Index of the puzzle being played: the player can switch puzzle without changing its intent. */
    private static final String STATE_PUZZLE_INDEX = "PUZZLE_PLAYER.PUZZLE_INDEX";

    private enum PuzzlePlayerAction {
        Exit,
        GoToPreviousPuzzle,
        GoToNextPuzzle,
        ChangeAnimationSpeed,
        AnimatePlayableItems,
        DisplayCellPositions,
        Help;

        private int getIconResId() {
            switch (this) {
                case Exit: return R.drawable.icon_exit;
                case GoToPreviousPuzzle: return R.drawable.icon_arrow_head_reversed;
                case GoToNextPuzzle: return R.drawable.icon_arrow_head;
                case ChangeAnimationSpeed: return R.drawable.icon_speed;
                case AnimatePlayableItems: return R.drawable.icon_sparkles;
                case DisplayCellPositions: return R.drawable.icon_position;
                case Help: return R.drawable.icon_question;
                default: throw new IllegalStateException("No icon found for puzzle action: " + this);
            }
        }

        private int getTextResId() {
            switch (this) {
                case Exit: return R.string.exit;
                case GoToPreviousPuzzle: return R.string.previous_puzzle;
                case GoToNextPuzzle: return R.string.next_puzzle;
                case ChangeAnimationSpeed: return R.string.animation_speed;
                case AnimatePlayableItems: return R.string.playable_items_animation;
                case DisplayCellPositions: return R.string.board_coordinates;
                case Help: return R.string.help;
                default: throw new IllegalStateException("No text found for puzzle action: " + this);
            }
        }

        private View.OnClickListener getOnClickListener(@NonNull PuzzlePlayerActivity activity) {
            switch (this) {
                case Exit: return activity::onExitClick;
                case GoToPreviousPuzzle: return activity::onPreviousPuzzleClick;
                case GoToNextPuzzle: return activity::onNextPuzzleClick;
                case ChangeAnimationSpeed: return activity::onChangeAnimationSpeedClick;
                case AnimatePlayableItems: return activity::onAnimatePlayableItems;
                case DisplayCellPositions: return activity::onDisplayCellPositionClick;
                case Help: return activity::onHelpClick;
                default: throw new IllegalStateException("No click listener found for puzzle action: " + this);
            }
        }
    }

    private static final class BlockedRequest {
        final InteractionRequest request;
        final GameContext context;

        BlockedRequest(@NonNull InteractionRequest request, @NonNull GameContext context) {
            this.request = request;
            this.context = context;
        }
    }

    private final AtomicReference<BlockedRequest> blockedRequest = new AtomicReference<>();

    private MaterialButton btnPuzzleActions;
    private ActionsMenuView amvPuzzleActions;

    private AnimationSpeedView asvAnimationSpeed;
    private View vwDialogBg;

    private PuzzleRulesView prvRules;

    private MaterialButton btnReset;

    private MaterialButton btnNextPuzzle;
    private HighlightView hlvNextPuzzle;
    private TextView txvNextPuzzle;

    private MaterialButton btnEndTurn;
    private TextView txvEndTurn;

    private TextView txvPuzzleName;
    private TextView txvAuthorName;
    private ImageView imvSolved;
    private TextView txvSolved;
    private PuzzleDifficultyView pdvDifficulty;

    private NemesisBlockerView nbvBlocker;
    private View vwBlockerBg;

    private PuzzleSource puzzleSource;
    private List<? extends PuzzleSave> puzzleSaves;
    private List<PuzzleSave> orderedPuzzleSaves = new ArrayList<>();
    private PuzzleSaveFilters puzzleFilters = PuzzleSaveFilters.NONE;

    private PuzzleSave puzzleSave;
    private NemesisMoves nemesisMoves;

    private CharacterSkins characterSkins;


    //region BASE ACTIVITY OVERRIDEN METHODS

    @Override
    protected int getMainLayoutId() {
        return R.id.clyMain_actPuzzlePlayer;
    }

    @Override
    protected void initViews() {
        super.initViews();

        btnPuzzleActions = findViewById(R.id.btnPuzzleActions_actPuzzlePlayer);
        vwDialogBg = findViewById(R.id.vwDialogBg_actPuzzlePlayer);
        amvPuzzleActions = findViewById(R.id.amvPuzzleActions_actPuzzlePlayer);
        for (PuzzlePlayerAction action : PuzzlePlayerAction.values()) {
            amvPuzzleActions.addActionButton(action.getIconResId(), action.getTextResId(),
                    action.ordinal(), action.getOnClickListener(this));
        }
        asvAnimationSpeed = findViewById(R.id.asvAnimationSpeed_actPuzzlePlayer);

        prvRules = findViewById(R.id.prvRules_actPuzzlePlayer);

        btnReset = findViewById(R.id.btnReset_actPuzzlePlayer);

        btnNextPuzzle = findViewById(R.id.btnNextPuzzle_actPuzzlePlayer);
        hlvNextPuzzle = findViewById(R.id.hlvNextPuzzle_actPuzzlePlayer);
        txvNextPuzzle = findViewById(R.id.txvNextPuzzle_actPuzzlePlayer);

        btnEndTurn = findViewById(R.id.btnEndTurn_actPuzzlePlayer);
        txvEndTurn = findViewById(R.id.txvEndTurn_actPuzzlePlayer);

        txvPuzzleName = findViewById(R.id.txvPuzzleName_actPuzzlePlayer);
        txvAuthorName = findViewById(R.id.txvAuthorName_actPuzzlePlayer);
        imvSolved = findViewById(R.id.imvSolved_actPuzzlePlayer);
        txvSolved = findViewById(R.id.txvSolved_actPuzzlePlayer);
        pdvDifficulty = findViewById(R.id.pdvDifficulty_actPuzzlePlayer);
        pdvDifficulty.setReadonly(true);

        nbvBlocker = findViewById(R.id.nbvBlocker_actPuzzlePlayer);
        vwBlockerBg = findViewById(R.id.vwBlockerBg_actPuzzlePlayer);
    }

    @Override
    protected void initListeners() {
        super.initListeners();

        // Puzzle actions listeners
        btnPuzzleActions.setOnClickListener(this::onPuzzleActionsClick);
        vwDialogBg.setOnClickListener(this::onDialogBgClick);
        asvAnimationSpeed.setChangeListener(this::onAnimationSpeedChange);
        asvAnimationSpeed.setOnClickListener(this::onAsvAnimationBgClick);

        btnReset.setOnClickListener(this::onResetClick);
        btnNextPuzzle.setOnClickListener(this::onNextPuzzleClick);
        btnEndTurn.setOnClickListener(this::onEndTurnClick);

        nbvBlocker.setOnInterruptClickListener(this::onBlockerInterruptClick);
    }

    @Override
    protected void initDatas() {
        super.initDatas();

        Settings settings = ((LeadersApplication) getApplication()).getSettings();
        characterSkins = settings.getCharacterSkins();
        cnvCardInfo.setCharacterSkins(characterSkins);

        updateAnimatePlayableIcon();
        updateCellPositionIcon();

        puzzleSource = PuzzleSource.valueOf(getIntent().getStringExtra(ExtraUtils.EXTRA_PUZZLE_SOURCE));
        // When the player is loading a saved puzzle, its index is sent through the intent
        int puzzleIdx = getIntent().getIntExtra(ExtraUtils.EXTRA_PUZZLE_INDEX, -1);
        Bundle restoredState = getRestoredState();
        if (restoredState != null) {
            // The player may have switched puzzle since the intent was created
            puzzleIdx = restoredState.getInt(STATE_PUZZLE_INDEX, puzzleIdx);
        }

        try {
            puzzleSaves = (puzzleSource == PuzzleSource.OfficialSelection) ?
                    JsonUtils.loadOfficialPuzzles(this) : JsonUtils.loadCustomPuzzles(this);
        } catch (JsonUtils.CorruptedFileException e) {
            if (puzzleSource == PuzzleSource.Editor && puzzleIdx == -1) {
                // A corrupted save file is not a problem to load an unsaved puzzle
                puzzleSaves = new ArrayList<>();
            } else {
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
        }

        updatePuzzleOrder(settings);
        GameHistory puzzleGameHistory = null;
        if (puzzleIdx != -1) {
            puzzleSave = puzzleSaves.get(puzzleIdx);
            puzzleGameHistory = puzzleSave.getPuzzleGameHistory();
        }

        // If explicit datas have been sent, they override the ones in the saved puzzle
        String puzzleDatas = getIntent().getStringExtra(ExtraUtils.EXTRA_PUZZLE_DATAS);
        if (puzzleDatas != null && !puzzleDatas.isEmpty()) {
            try {
                JSONObject joGameHistory = new JSONObject(puzzleDatas);
                puzzleGameHistory = (new GameHistorySerializer()).getFromJson(joGameHistory, new SerializationContext());
                if (puzzleSave != null) {
                    puzzleSave.updatePuzzleGameHistory(puzzleGameHistory);
                } else {
                    puzzleSave = CustomPuzzleSave.getDefault(puzzleGameHistory);
                }
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
        }

        amvPuzzleActions.setButtonEnabled(PuzzlePlayerAction.GoToNextPuzzle.ordinal(), canChangePuzzle());
        amvPuzzleActions.setButtonEnabled(PuzzlePlayerAction.GoToPreviousPuzzle.ordinal(), canChangePuzzle());

        if (puzzleGameHistory == null) {
            throw new IllegalStateException("No puzzle data received by the player");
        }

        nemesisMoves = NemesisMoves.loadForPuzzle(this, puzzleSave);
        updatePuzzleInfos();

        // After a destruction by the system, the attempt in progress takes priority over the puzzle start
        GameHistory snapshot = loadGameSnapshot();
        final GameHistory loadedHistory = snapshot != null ? snapshot : puzzleGameHistory;

        controller = new GameController(this);
        bdvBoard.post(() -> controller.startGame(loadedHistory));
    }

    @Override
    protected boolean supportsGameSnapshot() {
        return true;
    }

    @Override
    protected int getBoardViewId() {
        return R.id.bdvBoard_actPuzzlePlayer;
    }

    @Override
    protected int getUndoLastActionButtonId() {
        return R.id.btnUndoLastAction_actPuzzlePlayer;
    }

    @Override
    protected int getCharacterNotificationViewId() {
        return R.id.cnvCardInfo_actPuzzlePlayer;
    }

    @Override
    protected int getEndGameViewId() {
        return R.id.egvEndGame_actPuzzlePlayer;
    }

    @Override
    protected CharacterSkins getCharacterSkins() {
        return characterSkins;
    }

    @Override
    protected int getLayoutResId() {
        return R.layout.activity_puzzle_player;
    }

    @Override
    protected int getRootGuidelineResId() {
        return R.id.gdlRoot_actPuzzlePlayer;
    }

    @Nullable
    @Override
    protected Integer getBtnBackResId() {
        return null;
    }

    @Override
    protected boolean askForConfirmationBeforeFinish() {
        return false;
    }

    @NonNull
    @Override
    public ActivityType getActivityType() {
        return ActivityType.PuzzlePlayer;
    }

    @Override
    protected void doOnBackPressed() {
        if (puzzleSource == PuzzleSource.Editor && puzzleSaves != null && puzzleSave != null) {
            Intent intent = ActivityType.PuzzleEditor.getIntent(this);

            intent.putExtra(ExtraUtils.EXTRA_PUZZLE_INDEX, puzzleSaves.indexOf(puzzleSave));
            intent.putExtra(ExtraUtils.EXTRA_PUZZLE_DATAS, puzzleSave.getDatas().toString());

            goToActivity(intent, ActivityTransitionType.SlideLeft);
        } else {
            goToActivity(ActivityType.PuzzleMenu, ActivityTransitionType.SlideLeft);
        }
    }

    //endregion

    //region VIEWS CLICK LISTENER METHODS

    private void onResetClick(View v) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.alert_dialog_theme);
        builder.setTitle(R.string.new_attempt);
        builder.setMessage(R.string.restart_puzzle);
        builder.setPositiveButton(R.string.start_over, (dialogInterface, i) -> restartPuzzle());
        builder.setNegativeButton(R.string.cancel, null);
        builder.show();
    }

    private void onDialogBgClick(View v) {
        if (asvAnimationSpeed.getVisibility() == View.VISIBLE) {
            setAnimationSpeedVisible(false);
        } else {
            hidePuzzleActions();
        }
    }

    private void onAsvAnimationBgClick(View v) {
        // Dummy on click listener to prevent a "onDialogBgClick"
    }

    private void onAnimationSpeedChange(@NonNull AnimationSpeed speed) {
        animationSpeed = speed;
    }

    private void onPuzzleActionsClick(View v) {
        amvPuzzleActions.setVisibility(View.VISIBLE);
        vwDialogBg.setVisibility(View.VISIBLE);
    }

    //endregion

    //region INTERACTION UI METHODS

    @Override
    protected void clearInteractionUI(@NonNull GameContext gameContext) {
        super.clearInteractionUI(gameContext);

        // Request is cleared to ensure "onInteractionRequired"
        // won't be called again after the interaction clear
        blockedRequest.set(null);
        nbvBlocker.shutdownBlocker();
    }

    private void showEndGame(@NonNull TeamColor winnerColor, boolean isVictory) {
        GameContext gameContext = controller.getCurrentContext();

        EndGameType endGameType = isVictory ? EndGameType.Victory : EndGameType.Defeat;

        int titleId = isVictory ? R.string.victory_title : R.string.defeat_title;
        int subtitleId = isVictory ? R.string.victory_subtitle : R.string.defeat_subtitle;

        showEndGame(gameContext, winnerColor, endGameType, getString(titleId), getString(subtitleId));
    }

    private void saveProgress(boolean isSolved) {
        // Progression is never saved when a puzzle is tested in editor mode.
        if (puzzleSource == PuzzleSource.Editor) {
            return;
        }

        // We only save progress when a puzzle has been completed for the first time
        if (!isSolved && !puzzleSave.isSolved()) {
            return;
        }

        puzzleSave.setSolved(true);
        if (!puzzleSaves.contains(puzzleSave)) {
            throw new IllegalStateException("Cannot save progress for puzzle: " + puzzleSave.getName());
        }

        if (puzzleSave.getCategory() == PuzzleCategory.Official) {
            List<OfficialPuzzleSave> officialPuzzleSaves = new ArrayList<>();
            for (PuzzleSave officialPuzzleSave : puzzleSaves) {
                officialPuzzleSaves.add((OfficialPuzzleSave) officialPuzzleSave);
            }
            JsonUtils.saveOfficialPuzzles(this, officialPuzzleSaves);
        } else {
            List<CustomPuzzleSave> customPuzzleSaves = new ArrayList<>();
            for (PuzzleSave customPuzzleSave : puzzleSaves) {
                customPuzzleSaves.add((CustomPuzzleSave) customPuzzleSave);
            }
            puzzleSaves.sort(PuzzleSortMode.DIFFICULTY_ASC.getComparator());
            JsonUtils.saveCustomPuzzles(this, customPuzzleSaves);
        }
    }

    private void setNextPuzzleVisible(boolean visible) {
        txvNextPuzzle.setVisibility(visible ? View.VISIBLE : View.GONE);
        btnNextPuzzle.setVisibility(visible ? View.VISIBLE : View.GONE);
        hlvNextPuzzle.setVisibility(visible ? View.VISIBLE : View.GONE);
        btnUndoLastAction.setVisibility(visible ? View.GONE : View.VISIBLE);

        boolean showEndTurn = !visible && canEndTurn();
        btnEndTurn.setVisibility(showEndTurn ? View.VISIBLE : View.GONE);
        txvEndTurn.setVisibility(showEndTurn ? View.VISIBLE : View.GONE);
        realignButtons(showEndTurn);
        if (visible) {
            hlvNextPuzzle.startAnimation();
        } else {
            hlvNextPuzzle.stopAnimation();
        }
    }

    //endregion

    //region AUTO PLAY

    private void startAutoBlock(@NonNull InteractionRequest request, @NonNull GameContext context) {
        // If the puzzles have auto moves registered, we play them directly
        if (nemesisMoves != null) {
            controller.selectTarget(nemesisMoves.getBlockingTarget(controller.getHistory(), request));
            return;
        }

        // Without registered moves, we start an auto blocker which will search for a blocking move
        blockedRequest.set(new BlockedRequest(request, context));
        NemesisBlocker blocker = nbvBlocker.initBlocker(controller.getHistory(), request, this);
        if (blocker.canBeInterrupted()) {
            setBlockerVisible(true);
        }
        blocker.start();
    }

    @Override
    public void onBlockingActionFound(@NonNull InteractionTarget target) {
        blockedRequest.set(null);
        controller.selectTarget(target);
        setBlockerVisible(false);
    }

    @Override
    public void onSearchCompletedWithoutResult(@NonNull InteractionTarget defaultTarget) {
        blockedRequest.set(null);
        controller.selectTarget(defaultTarget);
        setBlockerVisible(false);
    }

    @Override
    public void onSearchCancelled() {
        // getAndSet guaranties a single consumer for the request
        BlockedRequest blocked = blockedRequest.getAndSet(null);

        setBlockerVisible(false);

        // Request is reapplied if the gameHandler is still waiting for a result so
        // the user can play the awaited move manually
        if (blocked != null && controller.isRequestPending(blocked.request)) {
            super.onInteractionRequired(blocked.request, blocked.context);
        }
    }

    private void setBlockerVisible(boolean visible) {
        runOnUiThread(() -> {
            nbvBlocker.setVisibility(visible ? View.VISIBLE : View.GONE);
            vwBlockerBg.setVisibility(visible ? View.VISIBLE : View.GONE);
        });
    }

    private void onBlockerInterruptClick(View v) {
        nbvBlocker.shutdownBlocker();
    }

    //endregion

    //region CONTROLLER METHODS

    @Override
    public void onInteractionRequired(@NonNull InteractionRequest request,
                                      @NonNull GameContext context) {
        runOnUiThread(() -> {
            if (nbvBlocker.canAutoBlock(request)) {
                startAutoBlock(request, context);
            } else {
                super.onInteractionRequired(request, context);
            }
        });
    }

    @Override
    public void onGameEnded(@NonNull Player winner, @NonNull GameContext context) {
        runOnUiThread(() -> {
            TeamColor winnerColor = winner.getTeamColor();
            boolean isVictory = winnerColor == PuzzleEditionUtils.getPuzzlePlayerTeamColor();

            saveProgress(isVictory);
            showEndGame(winnerColor, isVictory);
            updatePuzzleInfos();
            setNextPuzzleVisible(isVictory && canChangePuzzle());
        });
    }

    @Override
    public void onPhaseChanged(@NonNull GamePhase phase, @NonNull GameContext context) {
        throw new IllegalStateException("Phase change is not supported within the puzzle player");
    }

    //endregion

    //region ACTIONS METHODS

    private void onExitClick(View v) {
        doOnBackPressed();
    }

    private void onNextPuzzleClick(View v) {
        loadNeighborPuzzle(1);
    }

    private void onPreviousPuzzleClick(View v) {
        loadNeighborPuzzle(-1);
    }

    private void loadNeighborPuzzle(int direction) {
        PuzzleSave target = findNeighborPuzzle(direction);
        if (target != null) {
            loadPuzzle(target);
        }
    }

    @Nullable
    private PuzzleSave findNeighborPuzzle(int direction) {
        int size = orderedPuzzleSaves.size();
        int current = orderedPuzzleSaves.indexOf(puzzleSave);
        if (current == -1) {
            return null;
        }
        // step < size: we never come back to the current puzzle
        for (int step = 1; step < size; step++) {
            PuzzleSave candidate = orderedPuzzleSaves.get(Math.floorMod(current + direction * step, size));
            if (puzzleFilters.matches(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private void onChangeAnimationSpeedClick(View v) {
        amvPuzzleActions.setVisibility(View.GONE);
        asvAnimationSpeed.setSpeed(animationSpeed);
        setAnimationSpeedVisible(true);
    }

    private void onAnimatePlayableItems(View v) {
        if (animatePlayableItems) {
            bdvBoard.stopPlayableCharactersShineAnimation();
        } else {
            if (bdvBoard.canShinePlayableCharacters()) {
                bdvBoard.startPlayableCharactersShineAnimation();
            }
        }
        animatePlayableItems = !animatePlayableItems;
        updateAnimatePlayableIcon();

        hidePuzzleActions();
    }

    private void updateAnimatePlayableIcon() {
        amvPuzzleActions.setButtonIcon(
                PuzzlePlayerAction.AnimatePlayableItems.ordinal(),
                animatePlayableItems ? R.drawable.icon_sparkles_off : R.drawable.icon_sparkles
        );
    }

    private void onDisplayCellPositionClick(View v) {
        bdvBoard.setCellPositionVisible(!bdvBoard.isCellPositionVisible());
        updateCellPositionIcon();
        hidePuzzleActions();
    }

    private void updateCellPositionIcon() {
        amvPuzzleActions.setButtonIcon(
                PuzzlePlayerAction.DisplayCellPositions.ordinal(),
                bdvBoard.isCellPositionVisible() ? R.drawable.icon_position_off : R.drawable.icon_position
        );
    }

    private void onHelpClick(View v) {
        HelpUtils.getHelpDialog(this).show();
        hidePuzzleActions();
    }

    private void updatePuzzleInfos() {
        if (puzzleSaves.contains(puzzleSave)) {
            loadPuzzleInfos();
        } else {
            hidePuzzleInfos();
        }
        updateEndTurnState();
    }

    private void loadPuzzleInfos() {
        String authorName = puzzleSave.getAuthor();
        boolean isInEditor = puzzleSource == PuzzleSource.Editor;

        txvPuzzleName.setVisibility(View.VISIBLE);
        txvAuthorName.setVisibility(authorName.isEmpty() ? View.GONE : View.VISIBLE);
        pdvDifficulty.setVisibility(View.VISIBLE);
        imvSolved.setVisibility(isInEditor ? View.GONE : View.VISIBLE);
        txvSolved.setVisibility(isInEditor ? View.GONE : View.VISIBLE);

        txvPuzzleName.setText(puzzleSave.getName());
        txvAuthorName.setText(String.format(getString(R.string.by_author), authorName));
        pdvDifficulty.setDifficulty(puzzleSave.getDifficulty());

        int solvedColor = getSolvedColorRes();
        imvSolved.setImageResource(puzzleSave.isSolved() ? R.drawable.icon_crown : R.drawable.icon_crown_empty);
        imvSolved.setImageTintList(ContextCompat.getColorStateList(this, solvedColor));
        txvSolved.setText(puzzleSave.isSolved() ? R.string.puzzle_solved : R.string.puzzle_not_solved);
        txvSolved.setTextColor(getColor(solvedColor));
    }

    @ColorRes
    private int getSolvedColorRes() {
        if (!puzzleSave.isSolved()) {
            return R.color.darker_font;
        }

        switch (puzzleSave.getDifficulty()) {
            case Easy: return R.color.difficulty_easy;
            case Medium: return R.color.app_golden;
            case Hard: return R.color.difficulty_hard;
            case Extreme: return R.color.difficulty_extreme;
            default: throw new IllegalStateException("No solved color found matching difficulty: " + puzzleSave.getDifficulty());
        }
    }

    private void hidePuzzleInfos() {
        txvPuzzleName.setVisibility(View.GONE);
        txvAuthorName.setVisibility(View.GONE);
        pdvDifficulty.setVisibility(View.GONE);
        imvSolved.setVisibility(View.GONE);
        txvSolved.setVisibility(View.GONE);
    }

    private boolean canChangePuzzle() {
        return puzzleSource != PuzzleSource.Editor &&
                puzzleSaves.contains(puzzleSave) &&
                findNeighborPuzzle(1) != null;
    }

    private void setAnimationSpeedVisible(boolean visible) {
        asvAnimationSpeed.setVisibility(visible ? View.VISIBLE : View.GONE);
        vwDialogBg.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void hidePuzzleActions() {
        amvPuzzleActions.setVisibility(View.GONE);
        vwDialogBg.setVisibility(View.GONE);
    }

    //endregion

    //region END TURN METHODS

    private boolean canEndTurn() {
        // End turn is currently only handled for the introduction puzzle of the sniper
        return puzzleSave instanceof OfficialPuzzleSave &&
                ((OfficialPuzzleSave) puzzleSave).getId() == 40;
    }

    private void updateEndTurnState() {
        boolean canEndTurn = canEndTurn();

        prvRules.setText(canEndTurn ? R.string.formatted_puzzle_rules_turn_start : R.string.formatted_puzzle_rules);

        btnEndTurn.setVisibility(canEndTurn ? View.VISIBLE : View.GONE);
        txvEndTurn.setVisibility(canEndTurn ? View.VISIBLE : View.GONE);

        realignButtons(canEndTurn);
    }

    private void setEndTurnEnabled(boolean enabled) {
        btnEndTurn.setAlpha(enabled ? 1f : 0.5f);
        btnEndTurn.setClickable(enabled);
        txvEndTurn.setAlpha(enabled ? 1f : 0.5f);
    }

    private void realignButtons(boolean expand) {
        alignButton(btnReset, expand ? 0.166f : 0.25f);
        alignButton(btnUndoLastAction, expand ? 0.5f : 0.75f);
    }

    private void alignButton(@NonNull MaterialButton button, float horizontalBias) {
        ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) button.getLayoutParams();
        params.horizontalBias = horizontalBias;
        button.setLayoutParams(params);
    }

    private void onEndTurnClick(View v) {
        setEndTurnEnabled(false);

        GameContext gameContext = controller.getCurrentContext();
        clearInteractionUI(gameContext);

        GameHistory history = controller.getHistory();
        TeamColor opponentTeam = PuzzleEditionUtils.getPuzzlePlayerTeamColor().getOpposite();

        // If the sniper is not in range at the end of the player's turn, the player loses the game
        if (!SniperEvasionUtils.isLeaderInSniperRange(gameContext.getBoard(), opponentTeam)) {
            onGameEnded(GameHistoryQuery.getPlayerFromTeam(history, opponentTeam), gameContext);
            return;
        }

        // If an escape is possible for the opponent leader, the player loses the game
        List<CharacterActionMotion> escapeMotions = SniperEvasionUtils.findEscapeMotions(gameContext.getBoard());
        if (!escapeMotions.isEmpty()) {
            InteractionFeedback escapeFeedback = InteractionFeedback.createForCharacterAction(escapeMotions);
            bdvBoard.animateFeedback(escapeFeedback, animationSpeed, getCharacterSkins(), () ->
                    onGameEnded(GameHistoryQuery.getPlayerFromTeam(history, opponentTeam), gameContext)
            );
        } else {
            onGameEnded(gameContext.getCurrentPlayer(), gameContext);
        }
    }

    //endregion

    //region PUZZLE LOADING METHODS

    private void updatePuzzleOrder(@NonNull Settings settings) {
        PuzzleCategory category = puzzleSource == PuzzleSource.OfficialSelection
                ? PuzzleCategory.Official : PuzzleCategory.Custom;
        PuzzleSearchPreferences preferences = settings.getPuzzleSearchPreferences(category);

        puzzleFilters = preferences.getFilters();
        orderedPuzzleSaves = new ArrayList<>(puzzleSaves);
        orderedPuzzleSaves.sort(preferences.getSortMode().getComparator());
    }

    private void restartPuzzle() {
        controller.restartGame(puzzleSave.getPuzzleGameHistory());
        setNextPuzzleVisible(false);
        setEndTurnEnabled(canEndTurn());
    }

    private void loadPuzzle(@NonNull PuzzleSave puzzleSave) {
        this.puzzleSave = puzzleSave;
        nemesisMoves = NemesisMoves.loadForPuzzle(this, puzzleSave);

        restartPuzzle();
        updatePuzzleInfos();
        hidePuzzleActions();
    }

    //endregion

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Both can be null if initDatas stopped early (corrupted puzzle file)
        if (puzzleSaves != null && puzzleSave != null) {
            int puzzleIdx = puzzleSaves.indexOf(puzzleSave);
            if (puzzleIdx != -1) {
                outState.putInt(STATE_PUZZLE_INDEX, puzzleIdx);
            }
        }
    }

    @Override
    protected void onDestroy() {
        blockedRequest.set(null);
        nbvBlocker.shutdownBlocker();
        super.onDestroy();
    }
}