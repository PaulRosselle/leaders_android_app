package com.leaders.app.activities.replay;

import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.google.android.material.button.MaterialButton;
import com.leaders.R;
import com.leaders.app.activities.BaseActivity;
import com.leaders.app.animators.BanishmentActionAnimator;
import com.leaders.app.entities.CharacterSkins;
import com.leaders.app.entities.CorruptedDataDialog;
import com.leaders.app.entities.ReplaySave;
import com.leaders.app.enums.ActivityTransitionType;
import com.leaders.app.enums.ActivityType;
import com.leaders.app.enums.AnimationSpeed;
import com.leaders.app.enums.LeaderType;
import com.leaders.app.enums.PlayerWarning;
import com.leaders.app.utilities.AlignmentUtils;
import com.leaders.app.utilities.BoardFitUtils;
import com.leaders.app.utilities.ExtraUtils;
import com.leaders.app.utilities.GameActionUtils;
import com.leaders.app.utilities.JsonUtils;
import com.leaders.app.utilities.TeamColorUtils;
import com.leaders.app.views.ActionsMenuView;
import com.leaders.app.views.board.BoardView;
import com.leaders.app.views.board.ReadOnlyBoardView;
import com.leaders.app.views.character.CharacterDisplay;
import com.leaders.app.views.duel.PlayerHaloView;
import com.leaders.app.views.portrait.PortraitView;
import com.leaders.app.views.character.CharacterNotificationView;
import com.leaders.app.views.duel.PlayerBottomView;
import com.leaders.app.views.duel.PlayerTopView;
import com.leaders.app.views.duel.PlayerView;
import com.leaders.app.views.replay.ReplayCardsView;
import com.leaders.app.views.replay.ReplayControlsView;
import com.leaders.app.views.settings.AnimationSpeedView;
import com.leaders.gamelogic.actions.BanishmentAction;
import com.leaders.gamelogic.actions.IGameAction;
import com.leaders.gamelogic.actions.RecruitmentAction;
import com.leaders.gamelogic.actions.RecruitmentActionMotion;
import com.leaders.gamelogic.entities.Game;
import com.leaders.gamelogic.entities.GameContext;
import com.leaders.gamelogic.entities.Player;
import com.leaders.gamelogic.enums.GameActionType;
import com.leaders.gamelogic.enums.RecruitmentMotionType;
import com.leaders.gamelogic.enums.TeamColor;
import com.leaders.gamelogic.enums.WarningType;
import com.leaders.gamelogic.queries.ActionReversalQuery;
import com.leaders.puzzlelogic.utilities.SniperEvasionUtils;

import java.util.Collections;
import java.util.List;

public final class ReplayViewerActivity extends BaseActivity implements ReplayControlsView.ReplayControlsListener {
    private enum ReplayViewerAction {
        ChangeAnimationSpeed,
        ChangePlayerPerspective,
        DisplayCellPositions,
        ShowCards;

        private int getIconResId() {
            switch (this) {
                case ChangeAnimationSpeed: return R.drawable.icon_speed;
                case ChangePlayerPerspective: return R.drawable.icon_swap;
                case DisplayCellPositions: return R.drawable.icon_position;
                case ShowCards: return R.drawable.icon_cards;
                default: throw new IllegalStateException("No icon found for replay viewer action: " + this);
            }
        }

        private int getTextResId() {
            switch (this) {
                case ChangeAnimationSpeed: return R.string.animation_speed;
                case ChangePlayerPerspective: return R.string.switch_side;
                case DisplayCellPositions: return R.string.board_coordinates;
                case ShowCards: return R.string.character_cards;
                default: throw new IllegalStateException("No text found for replay viewer action: " + this);
            }
        }

        private View.OnClickListener getOnClickListener(ReplayViewerActivity activity) {
            switch (this) {
                case ChangeAnimationSpeed: return activity::onChangeAnimationSpeedClick;
                case ChangePlayerPerspective: return activity::onChangeBoardOrientationClick;
                case DisplayCellPositions: return activity::onDisplayCellPositionsClick;
                case ShowCards: return activity::onShowCardsClick;
                default: throw new IllegalStateException("No click listener found for replay viewer action: " + this);
            }
        }
    }

    private ReadOnlyBoardView bdvBoard;
    private ReplayControlsView rcvControls;
    private ReplayCardsView ravCards;

    private TextView txvReplayName;
    private PlayerTopView ptvTopPlayer;
    private PlayerBottomView pbvBottomPlayer;
    private PortraitView ptvBannedPortrait;

    private PlayerHaloView phvTopPlayer;
    private PlayerHaloView phvBottomPlayer;

    private MaterialButton btnActions;
    private ActionsMenuView amvActions;
    private CharacterNotificationView cnvCardInfo;
    private AnimationSpeedView asvAnimationSpeed;
    private View vwDialogBg;

    private ReplaySave replaySave;

    private AnimationSpeed animationSpeed;
    private TeamColor playerPerspective;
    private boolean showCards;


    //region BASE ACTIVITY OVERRIDEN METHODS

    @Override
    protected void initViews() {
        super.initViews();

        bdvBoard = findViewById(R.id.bdvBoard_actReplayViewer);
        bdvBoard.setAlwaysUseDefaultSkins(true);
        rcvControls = findViewById(R.id.rcvControls_actReplayViewer);
        ravCards = findViewById(R.id.ravCards_actReplayViewer);

        txvReplayName = findViewById(R.id.txvReplayName_actReplayViewer);
        ptvTopPlayer = findViewById(R.id.ptvTopPlayer_actReplayViewer);
        pbvBottomPlayer = findViewById(R.id.pbvBottomPlayer_actReplayViewer);
        pbvBottomPlayer.setInfoVisible(false);
        ptvBannedPortrait = findViewById(R.id.ptvBannedPortrait_actReplayViewer);

        phvTopPlayer = findViewById(R.id.phvTopPlayer_actReplayViewer);
        phvBottomPlayer = findViewById(R.id.phvBottomPlayer_actReplayViewer);

        btnActions = findViewById(R.id.btnActions_actReplayViewer);
        amvActions = findViewById(R.id.amvActions_actReplayViewer);
        for (ReplayViewerAction action : ReplayViewerAction.values()) {
            amvActions.addActionButton(
                    action.getIconResId(),
                    action.getTextResId(),
                    action.ordinal(),
                    action.getOnClickListener(this)
            );
        }
        cnvCardInfo = findViewById(R.id.cnvCardInfo_actReplayViewer);
        asvAnimationSpeed = findViewById(R.id.asvAnimationSpeed_actReplayViewer);
        vwDialogBg = findViewById(R.id.vwDialogBg_actReplayViewer);
    }

    @Override
    protected void initListeners() {
        super.initListeners();

        rcvControls.setControlsListener(this);
        ravCards.setOnCardPortraitLongClick(this::onPortraitLongClick);

        bdvBoard.setOnCharacterLongClickListener(this::onCharacterLongClick);

        btnActions.setOnClickListener(this::onActionsClick);
        asvAnimationSpeed.setChangeListener(this::onAnimationSpeedChange);
        asvAnimationSpeed.setOnClickListener(this::onAsvAnimationBgClick);
        cnvCardInfo.setOnClickListener(this::onCardInfoClick);
        vwDialogBg.setOnClickListener(this::onDialogBgClick);
    }

    @Override
    protected void initDatas() {
        super.initDatas();

        animationSpeed = AnimationSpeed.Normal;
        playerPerspective = TeamColor.Black;
        showCards = false;

        List<ReplaySave> replaySaves;
        try {
            replaySaves = JsonUtils.loadReplays(this);
        } catch (JsonUtils.CorruptedFileException e) {
            CorruptedDataDialog.show(this,
                    this::recreate,
                    () -> {
                        JsonUtils.discardCorruptedFile(this, e);
                        doOnBackPressed();
                    },
                    this::doOnBackPressed);
            // The rest of initDatas needs replaySaves
            return;
        }

        Intent intent = getIntent();
        int replayIndex = intent.getIntExtra(ExtraUtils.EXTRA_REPLAY_INDEX, -1);
        if (replayIndex < 0 || replayIndex >= replaySaves.size()) {
            throw new IllegalArgumentException("Invalid replay viewer intent: replay index missing");
        }

        ReplaySave intentReplaySave = replaySaves.get(replayIndex);

        bdvBoard.post(() -> {
            loadReplay(intentReplaySave);
            realignBoardView(false, false);
        });
    }

    @Override
    protected int getLayoutResId() {
        return R.layout.activity_replay_viewer;
    }

    @Override
    protected int getRootGuidelineResId() {
        return R.id.gdlRoot_actReplayViewer;
    }

    @NonNull
    @Override
    protected Integer getBtnBackResId() {
        return R.id.btnBack_actReplayViewer;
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
        return false;
    }

    @NonNull
    @Override
    public ActivityType getActivityType() {
        return ActivityType.ReplayViewer;
    }

    @Override
    protected void doOnBackPressed() {
        goToActivity(ActivityType.ReplayMenu, ActivityTransitionType.SlideLeft);
    }

    //endregion

    public void realignBoardView(boolean alignBottom, boolean animate) {
        AlignmentUtils.alignBoardView(
                alignBottom,
                bdvBoard,
                pbvBottomPlayer,
                Collections.singletonList(phvBottomPlayer),
                alignBottom ? Collections.singletonList(ravCards) : Collections.emptyList(),
                animate,
                alignBottom ? getBoardWidthForCards() : -1
        );
    }

    private int getBoardWidthForCards() {
        ConstraintLayout clyMain = findViewById(R.id.clyMain_actReplayViewer);
        float d = getResources().getDisplayMetrics().density;

        int top = findViewById(R.id.btnBack_actReplayViewer).getBottom();
        int bottom = rcvControls.getTop();
        int fullWidth = clyMain.getWidth() - Math.round(16 * d);
        if (fullWidth <= 0 || bottom <= top) {
            return -1;
        }

        int cardsMin = ravCards.computeMinHeight(fullWidth, BoardFitUtils.MIN_VISIBLE_PORTRAIT_ROWS);
        int fixed = Math.round(40 * d) + cardsMin;
        float stack = BoardView.HEIGHT_TO_WIDTH_RATIO * (1f + 2f * BoardView.PLAYER_HEADER_TO_HEIGHT_RATIO);

        return BoardFitUtils.computeBoardWidth(bottom - top, fixed, stack, fullWidth);
    }

    //region UI UPDATE METHODS

    private void loadReplay(@NonNull ReplaySave replaySave) {
        this.replaySave = replaySave;

        txvReplayName.setText(replaySave.getName());
        setPlayerPerspective(playerPerspective);
        ravCards.initPortraits(replaySave.getGameMode());

        rcvControls.loadReplay(replaySave);
    }

    @NonNull
    private Player getPlayerFromTeam(@NonNull TeamColor teamColor) {
        for (Player player : replaySave.getPlayers()) {
            if (player.getTeamColor() == teamColor) {
                return player;
            }
        }

        throw new IllegalStateException("No player found for team " + teamColor);
    }

    private LeaderType getPlayerLeaderType(@NonNull TeamColor teamColor) {
        for (IGameAction action : replaySave.getReplayGameHistory().getConfig().getInitialPlacements()) {
            if (action.getActionType() != GameActionType.Recruitment) {
                continue;
            }

            for (RecruitmentActionMotion motion : ((RecruitmentAction) action).getMotions()) {
                if (motion.getMotionType() == RecruitmentMotionType.Add &&
                        motion.getCharacter().getCharacterType().getCharacterCard().isLeader() &&
                        motion.getCharacter().getTeamColor() == teamColor) {
                    return LeaderType.getFromCharacterType(motion.getCharacter().getCharacterType());
                }
            }
        }

        throw new IllegalStateException("No leader found for team " + teamColor);
    }

    private void setPlayerPerspective(@NonNull TeamColor playerPerspective) {
        this.playerPerspective = playerPerspective;
        bdvBoard.setOrientation(TeamColorUtils.getOrientation(playerPerspective));

        Player bottomPlayer = getPlayerFromTeam(playerPerspective);
        Player topPlayer = getPlayerFromTeam(playerPerspective.getOpposite());

        ptvTopPlayer.setPlayer(topPlayer, getPlayerLeaderType(topPlayer.getTeamColor()));
        pbvBottomPlayer.setPlayer(bottomPlayer, getPlayerLeaderType(bottomPlayer.getTeamColor()));
    }

    private void updateCards() {
        updateCards(rcvControls.getReplayGame());
    }


    private void updateCards(@NonNull Game game) {
        if (showCards) {
            ravCards.updatePortraits(game, replaySave.getGameMode());
        }
    }

    private void updatePlayers() {
        updatePlayers(rcvControls.getReplayGame());
    }

    private void updatePlayers(@NonNull Game game) {
        boolean isCurrentPlayerPerspective = playerPerspective == rcvControls.getReplayCurrentTeam();

        phvTopPlayer.setVisibility(isCurrentPlayerPerspective ? View.GONE : View.VISIBLE);
        phvBottomPlayer.setVisibility(isCurrentPlayerPerspective ? View.VISIBLE : View.INVISIBLE);

        ptvTopPlayer.setWarningVisible(
                getPlayerWarning(game, playerPerspective.getOpposite()) == PlayerWarning.BARRAGE
        );
        pbvBottomPlayer.applyWarning(getPlayerWarning(game, playerPerspective));
    }

    @Nullable
    private PlayerWarning getPlayerWarning(@NonNull Game game, @NonNull TeamColor teamColor) {
        boolean hasBarrageWarning = game.getPlayerWarningCount(teamColor, WarningType.Barrage) > 0;
        boolean hasSniperWarning = SniperEvasionUtils.isLeaderThreatened(game.getBoard(), teamColor);

        if (hasBarrageWarning && hasSniperWarning) {
            return PlayerWarning.SNIPER_AND_BARRAGE;
        }

        if (hasBarrageWarning) {
            return PlayerWarning.BARRAGE;
        }

        if (hasSniperWarning) {
            return PlayerWarning.SNIPER;
        }

        return null;
    }

    private void updateTransformedCharacters() {
        updateTransformedCharacters(rcvControls.getReplayGame());
    }

    private void updateTransformedCharacters(@NonNull Game game) {
        bdvBoard.updateTransformedDisplays(GameContext.getCurrentTransformedCharacters(game));
    }

    private void setShowCards(boolean showCards) {
        this.showCards = showCards;

        realignBoardView(showCards, true);

        if (showCards) {
            updateCards();
        }
        ravCards.setVisibility(showCards ? View.VISIBLE : View.GONE);
    }


    //endregion

    //region VIEWS LISTENER METHODS

    private boolean onCharacterLongClick(@NonNull CharacterDisplay characterDisplay) {
        cnvCardInfo.toggle(characterDisplay.getCharacterType(), characterDisplay.getTransformedCharacterType());
        return true;
    }

    private boolean onPortraitLongClick(View v) {
        cnvCardInfo.toggle(((PortraitView) v).getPortraitCard(), null);
        return true;
    }

    private void onActionsClick(View v) {
        rcvControls.doPause();
        setActionsVisible(true);
    }

    private void onCardInfoClick(View v) {
        cnvCardInfo.hide();
    }

    private void onDialogBgClick(View v) {
        if (asvAnimationSpeed.getVisibility() == View.VISIBLE) {
            setAnimationSpeedVisible(false);
        } else {
            setActionsVisible(false);
        }
    }

    private void onAsvAnimationBgClick(View v) {
        // Dummy on click listener to prevent a "onDialogBgClick"
    }

    private void onAnimationSpeedChange(@NonNull AnimationSpeed speed) {
        animationSpeed = speed;
    }

    //endregion

    //region ACTIONS METHODS

    private void onChangeAnimationSpeedClick(View v) {
        amvActions.setVisibility(View.GONE);
        setAnimationSpeedVisible(true);
    }

    private void onChangeBoardOrientationClick(View v) {
        setPlayerPerspective(playerPerspective.getOpposite());
        updatePlayers();
        setActionsVisible(false);
    }

    private void onDisplayCellPositionsClick(View v) {
        boolean positionVisible = !bdvBoard.isCellPositionVisible();
        amvActions.setButtonIcon(
                ReplayViewerAction.DisplayCellPositions.ordinal(),
                positionVisible ? R.drawable.icon_position_off : R.drawable.icon_position
        );
        bdvBoard.setCellPositionVisible(positionVisible);

        setActionsVisible(false);
    }

    private void onShowCardsClick(View v) {
        setShowCards(!showCards);
        setActionsVisible(false);
    }

    private void setAnimationSpeedVisible(boolean visible) {
        asvAnimationSpeed.setVisibility(visible ? View.VISIBLE : View.GONE);
        vwDialogBg.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void setActionsVisible(boolean visible) {
        amvActions.setVisibility(visible ? View.VISIBLE : View.GONE);
        vwDialogBg.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    //endregion

    //region REPLAY CONTROL METHODS

    @Override
    public void onReplayLoaded(@NonNull Game game) {
        bdvBoard.setBoard(game.getBoard());
        updateCards(game);
        updatePlayers(game);
        updateTransformedCharacters(game);
    }

    @Override
    public void onStepPlayed(@Nullable IGameAction action, boolean playInReverse, @NonNull Runnable onActionEnd) {
        updateCards();
        updatePlayers();
        updateTransformedCharacters();

        if (action != null && GameActionUtils.isAnimatable(action)) {
            playAction(action, playInReverse, onActionEnd);
        } else {
            onActionEnd.run();
        }
    }

    private void playAction(@NonNull IGameAction action, boolean playInReverse, @NonNull Runnable onActionEnd) {
        if (action instanceof BanishmentAction) {
            animateBanishment((BanishmentAction) action, playInReverse, onActionEnd);
        } else {
            IGameAction actionToPlay;
            if (playInReverse && ActionReversalQuery.isReversible(action)) {
                actionToPlay = ActionReversalQuery.reverse(action);
            } else {
                actionToPlay = action;
            }

            Runnable endRunnable = () -> {
                updateTransformedCharacters();
                onActionEnd.run();
            };
            GameActionUtils.animate(bdvBoard, actionToPlay, endRunnable, animationSpeed, new CharacterSkins());
        }
    }

    //endregion

    //region BANISHMENT ANIMATION METHODS

    private void animateBanishment(@NonNull BanishmentAction action,
                                   boolean playInReverse,
                                   @NonNull Runnable onActionEnd) {
        if (ptvBannedPortrait.getWidth() <= 0 || ptvBannedPortrait.getHeight() <= 0) {
            throw new IllegalStateException("Cannot animate banishment: banned portrait has not been measured yet");
        }

        PlayerView playerBanView = playerPerspective == action.getTeamColor() ? pbvBottomPlayer : ptvTopPlayer;

        int[] boardLocation = new int[2];
        int[] playerLocation = new int[2];

        bdvBoard.getLocationOnScreen(boardLocation);
        playerBanView.getLocationOnScreen(playerLocation);

        float portraitWidth = ptvBannedPortrait.getWidth();
        float portraitHeight = ptvBannedPortrait.getHeight();

        float[] boardPosition = offsetToViewCenter(boardLocation, bdvBoard, portraitWidth, portraitHeight);
        float[] playerPosition = offsetToViewCenter(playerLocation, playerBanView, portraitWidth, portraitHeight);

        new BanishmentActionAnimator(animationSpeed).animate(
                getBanishmentMotionType(playInReverse),
                ptvBannedPortrait, boardPosition, playerPosition,
                action.getCharacterCard(), onActionEnd
        );
    }

    private BanishmentActionAnimator.BanishmentMotionType getBanishmentMotionType(boolean isReversedBan) {
        return isReversedBan ?
                BanishmentActionAnimator.BanishmentMotionType.Unban :
                BanishmentActionAnimator.BanishmentMotionType.Ban;
    }

    private float[] offsetToViewCenter(@NonNull int[] basePosition, @NonNull View offsetView,
                                       float viewWidth, float viewHeight) {
        return new float[]{
                basePosition[0] + offsetView.getWidth() / 2f - viewWidth / 2f,
                basePosition[1] + offsetView.getHeight() / 2f - viewHeight / 2f
        };
    }

    //endregion
}