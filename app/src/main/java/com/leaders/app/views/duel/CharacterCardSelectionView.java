package com.leaders.app.views.duel;

import android.animation.ValueAnimator;
import android.content.Context;
import android.transition.Fade;
import android.transition.Transition;
import android.transition.TransitionManager;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.leaders.R;
import com.leaders.app.entities.CharacterSkins;
import com.leaders.app.entities.PortraitInfo;
import com.leaders.app.enums.PortraitDisplayMode;
import com.leaders.app.utilities.CharacterCardUtils;
import com.leaders.app.views.decoration.OrnateFrameView;
import com.leaders.app.views.portrait.PortraitGroupView;
import com.leaders.app.views.portrait.PortraitView;
import com.leaders.app.views.decoration.FrameShineView;
import com.leaders.gamelogic.entities.SelectableCharacterCard;
import com.leaders.gamelogic.enums.CharacterCard;
import com.leaders.gamelogic.enums.CharacterCardSelectionStatus;
import com.leaders.gamelogic.enums.GameMode;
import com.leaders.gamelogic.enums.GamePhaseType;
import com.leaders.gamelogic.interactions.InteractionResultType;
import com.leaders.gamelogic.interactions.InteractionTarget;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class CharacterCardSelectionView extends ConstraintLayout {
    public interface OnCardSelectedListener {
        void onRecruitmentCardSelected(@NonNull InteractionTarget target);
        void onBanishmentCardSelected();
        void onNotSelectableCardClick();
    }

    private final OrnateFrameView ofvPortraits;
    private final LinearLayout llyPortraits;
    private final ScrollView scvPortraits;
    private final FrameShineView fsvShineEffect;

    private static final int SHINE_CYCLE_PAUSE = 2000;
    private static final int SHINE_ANIMATION_INTERVAL = FrameShineView.SHINE_ANIMATION_DURATION;
    @Nullable
    private ValueAnimator shineAnimator;

    private int portraitsPerGroup;
    private int portraitSpacing;
    @Nullable
    private List<InteractionTarget> targets;
    @Nullable
    private InteractionTarget selectedTarget;

    @NonNull
    private CharacterSkins characterSkins;

    private OnLongClickListener onPortraitLongClickListener;
    private OnCardSelectedListener onCardSelectedListener;

    public CharacterCardSelectionView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        targets = null;
        selectedTarget = null;
        characterSkins = new CharacterSkins();

        inflate(context, R.layout.view_character_card_selection, this);

        llyPortraits = findViewById(R.id.llyPortraits_vwCharacterCardSelection);
        scvPortraits = findViewById(R.id.scvPortraits_vwCharacterCardSelection);
        ofvPortraits = findViewById(R.id.ofvForeground_vwCharacterCardSelection);
        fsvShineEffect = findViewById(R.id.fsvShineEffect_vwCharacterCardSelection);

        applyGameModeParams(GameMode.Discovery);
    }

    public void applyGameModeParams(@NonNull GameMode gameMode) {
        // Portrait display params changes depending on the game mode
        ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) scvPortraits.getLayoutParams();
        if (gameMode == GameMode.Discovery) {
            portraitsPerGroup = 3;
            portraitSpacing = 16;
            params.height = ConstraintLayout.LayoutParams.WRAP_CONTENT;
        } else {
            portraitsPerGroup = 6;
            portraitSpacing = 2;
            params.height = ConstraintLayout.LayoutParams.MATCH_CONSTRAINT;
        }
    }

    public void applyTurnPhase(@NonNull GamePhaseType gamePhaseType) {
        ofvPortraits.setColorTint(gamePhaseType == GamePhaseType.Banishment ?
                R.color.app_red : R.color.app_golden
        );
    }

    public void applyTargets(@NonNull List<InteractionTarget> targets) {
        this.targets = targets;
        selectedTarget = null;
        updatePortraitsFromTargets();
    }

    public void applyCards(@NonNull List<SelectableCharacterCard> selectableCards) {
        this.targets = null;
        selectedTarget = null;
        updatePortraitsFromCards(selectableCards);
    }

    @Nullable
    public InteractionTarget getSelectedTarget() {
        return selectedTarget;
    }

    public boolean hasTargets() {
        return targets != null && !targets.isEmpty();
    }

    private void updatePortraitsFromTargets() {
        List<InteractionTarget> sortedTargets = getSortedTargets();

        List<PortraitInfo> portraitInfos = new ArrayList<>();
        for (InteractionTarget target : sortedTargets) {
            SelectableCharacterCard selectableCard = getSelectableCardFromTarget(target);
            portraitInfos.add(new PortraitInfo(
                    selectableCard.getCharacterCard(),
                    characterSkins.getCharacterSkin(selectableCard.getCharacterCard()),
                    selectableCard.getSelectionStatus() == CharacterCardSelectionStatus.AlreadyBanned,
                    PortraitDisplayMode.Default,
                    selectableCard.getTeamColor(),
                    target
            ));
        }

        updatePortraits(portraitInfos);
    }

    private void updatePortraitsFromCards(@NonNull List<SelectableCharacterCard> selectableCards) {
        List<SelectableCharacterCard> sortedSelectableCards = getSortedSelectableCards(selectableCards);

        List<PortraitInfo> portraitInfos = new ArrayList<>();
        for (SelectableCharacterCard selectableCard : sortedSelectableCards) {
            portraitInfos.add(new PortraitInfo(
                    selectableCard.getCharacterCard(),
                    characterSkins.getCharacterSkin(selectableCard.getCharacterCard()),
                    selectableCard.getSelectionStatus() == CharacterCardSelectionStatus.AlreadyBanned,
                    selectableCard.getTeamColor()
            ));
        }

        updatePortraits(portraitInfos);
    }

    private void updatePortraits(@NonNull List<PortraitInfo> portraitInfos) {
        llyPortraits.removeAllViews();

        for (int start = 0; start < portraitInfos.size(); start += portraitsPerGroup) {
            int end = Math.min(start + portraitsPerGroup, portraitInfos.size());

            List<PortraitInfo> groupPortraitInfos = new ArrayList<>(end - start);
            for (int groupIdx = start; groupIdx < end; groupIdx++) {
                groupPortraitInfos.add(portraitInfos.get(groupIdx));
            }

            addPortraitsGroup(groupPortraitInfos);
        }

        scvPortraits.setVisibility(VISIBLE);
        updatePortraitsScrollView();
    }

    private void addPortraitsGroup(@NonNull List<PortraitInfo> groupPortraitInfos) {
        PortraitGroupView portraitsGroupView = new PortraitGroupView(
                getContext(), groupPortraitInfos, portraitsPerGroup
        );

        for (PortraitView portraitView : portraitsGroupView.getPortraits()) {
            portraitView.setAlpha(portraitView.getTarget() != null ? 1f : 0.6f);
        }

        portraitsGroupView.setPortraitsClickListener(this::onPortraitClick);
        portraitsGroupView.setPortraitsLongClickListener(onPortraitLongClickListener);
        portraitsGroupView.setPortraitSpacing(portraitSpacing);

        llyPortraits.addView(portraitsGroupView, getPortraitsGroupLP());
    }

    @NonNull
    private List<InteractionTarget> getSortedTargets() {
        if (targets == null) {
            return Collections.emptyList();
        }

        // Portrait targets are sorted based on their card sort order
        List<CharacterCard> allCards = new ArrayList<>(Arrays.asList(CharacterCard.values()));
        Context context = getContext();
        CharacterCardUtils.sort(context, allCards);

        // Banned cards are added at the very end of the list
        List<InteractionTarget> sortedBannedTargets = new ArrayList<>();
        List<InteractionTarget> sortedTargets = new ArrayList<>();

        for (CharacterCard card : allCards) {
            Optional<InteractionTarget> matchingTarget = targets.stream()
                    .filter(target -> getSelectableCardFromTarget(target).getCharacterCard() == card)
                    .findFirst();

            if (matchingTarget.isPresent()) {
                if (getSelectableCardFromTarget(matchingTarget.get()).getSelectionStatus() == CharacterCardSelectionStatus.AlreadyBanned) {
                    sortedBannedTargets.add(matchingTarget.get());
                } else {
                    sortedTargets.add(matchingTarget.get());
                }
            }
        }
        sortedTargets.addAll(sortedBannedTargets);

        return sortedTargets;
    }

    @NonNull
    private List<SelectableCharacterCard> getSortedSelectableCards(@NonNull List<SelectableCharacterCard> selectableCards) {
        // Portrait selectable cards are sorted based on their card sort order
        List<CharacterCard> allCards = new ArrayList<>(Arrays.asList(CharacterCard.values()));
        Context context = getContext();
        CharacterCardUtils.sort(context, allCards);

        // Banned cards are added at the very end of the list
        List<SelectableCharacterCard> sortedBannedCards = new ArrayList<>();
        List<SelectableCharacterCard> sortedSelectableCards = new ArrayList<>();
        for (CharacterCard card : allCards) {
            Optional<SelectableCharacterCard> matchingSelectableCard = selectableCards.stream()
                    .filter(selectableCard -> selectableCard.getCharacterCard() == card).findFirst();
            if (matchingSelectableCard.isPresent()) {
                if (matchingSelectableCard.get().getSelectionStatus() == CharacterCardSelectionStatus.AlreadyBanned) {
                    sortedBannedCards.add(matchingSelectableCard.get());
                } else {
                    sortedSelectableCards.add(matchingSelectableCard.get());
                }
            }
        }
        sortedSelectableCards.addAll(sortedBannedCards);

        return sortedSelectableCards;
    }

    private void onPortraitClick(View v) {
        PortraitView portraitView = (PortraitView) v;

        InteractionTarget target = portraitView.getTarget();
        if (target == null) {
            return;
        }

        if (target.getCategory().getResultType() != InteractionResultType.SelectableCharacterCardChosen) {
            throw new IllegalStateException("Invalid portrait target category: " + target.getCategory());
        }

        SelectableCharacterCard selectedCard = getSelectableCardFromTarget(target);

        switch (selectedCard.getSelectionStatus()) {
            case NotSelectable: onNotSelectableCardClick();
                break;

            case Recruitable: onRecruitableCardSelected(target);
                break;

            case Banishable: onBanishableCardSelected(target);
                break;

            case RecruitmentImpossible:
            case AlreadyBanned:
                onInvalidCardSelected(selectedCard);
                break;

            default: throw new IllegalStateException("Unexpected selectable card status: " + selectedCard.getSelectionStatus());
        }
    }

    private SelectableCharacterCard getSelectableCardFromTarget(@NonNull InteractionTarget target) {
        return Objects.requireNonNull(
                target.getChosenSelectableCharacterCard(),
                "Invalid portrait target: selectable character card missing"
        );
    }

    private void onNotSelectableCardClick() {
        if (onCardSelectedListener != null) {
            onCardSelectedListener.onNotSelectableCardClick();
        }
    }

    private void onRecruitableCardSelected(@NonNull InteractionTarget target) {
        selectedTarget = target;

        if (onCardSelectedListener != null) {
            onCardSelectedListener.onRecruitmentCardSelected(target);
        }
    }
    private void onBanishableCardSelected(@NonNull InteractionTarget target) {
        selectedTarget = target;
        for (int i = 0; i < llyPortraits.getChildCount(); i++) {
            PortraitGroupView groupView = (PortraitGroupView) llyPortraits.getChildAt(i);
            for (PortraitView portraitView : groupView.getPortraits()) {
                if (selectedTarget == portraitView.getTarget()) {
                    portraitView.setUseBannedDisplay(true);
                } else {
                    boolean alreadyBanned = Objects.requireNonNull(
                            Objects.requireNonNull(portraitView.getTarget(),
                                            "Invalid portrait: target missing")
                                    .getChosenSelectableCharacterCard(),
                                    "Invalid portrait target: card missing")
                            .getSelectionStatus() == CharacterCardSelectionStatus.AlreadyBanned;
                    if (!alreadyBanned) {
                        portraitView.setUseBannedDisplay(false);
                    }
                }
            }
        }

        if (onCardSelectedListener != null) {
            onCardSelectedListener.onBanishmentCardSelected();
        }
    }

    private void onInvalidCardSelected(@NonNull SelectableCharacterCard selectedCard) {
        // Without a valid target, invalid cards are considered like not selectable cards
        if (targets == null) {
            if (onCardSelectedListener != null) {
                onCardSelectedListener.onNotSelectableCardClick();
            }
        }

        String messageFormat;
        if (selectedCard.getSelectionStatus() == CharacterCardSelectionStatus.AlreadyBanned) {
            messageFormat = getContext().getString(R.string.card_already_banned);
        } else {
            messageFormat = getContext().getString(R.string.card_cannot_be_recruited);
        }
        String cardName = getContext().getString(CharacterCardUtils.getNameId(selectedCard.getCharacterCard()));

        Toast.makeText(getContext(), String.format(messageFormat, cardName), Toast.LENGTH_SHORT).show();
    }

    private void updatePortraitsScrollView() {
        ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) scvPortraits.getLayoutParams();

        int availableHeight = scvPortraits.getMeasuredHeight();
        if (availableHeight <= 0) {
            scvPortraits.post(this::updatePortraitsScrollView);
            return;
        }

        int portraitsHeight = llyPortraits.getMeasuredHeight();

        if (portraitsHeight <= availableHeight) {
            // The whole portraits linear layout fits on screen.
            // Let the ScrollView have its natural width and center it.
            params.height = ConstraintLayout.LayoutParams.WRAP_CONTENT;

        } else {
            // The portraits linear layout is wider than the screen.
            // Make the ScrollView fill the available width so it can scroll.
            params.height = ConstraintLayout.LayoutParams.MATCH_CONSTRAINT;

        }

        scvPortraits.setLayoutParams(params);
    }

    private LinearLayout.LayoutParams getPortraitsGroupLP() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        );

        int marginValueInPx = (int) (2 * getResources().getDisplayMetrics().density);
        layoutParams.topMargin = marginValueInPx;
        layoutParams.bottomMargin = marginValueInPx;
        layoutParams.weight = 1;

        return layoutParams;
    }

    public void setCharacterSkins(@NonNull CharacterSkins characterSkins) {
        this.characterSkins = characterSkins;
    }

    public void setOnPortraitLongClickListener(OnLongClickListener onPortraitLongClickListener) {
        this.onPortraitLongClickListener = onPortraitLongClickListener;
    }

    public void setOnCardSelectedListener(OnCardSelectedListener onCardSelectedListener) {
        this.onCardSelectedListener = onCardSelectedListener;
    }

    public void setOnScrollViewClickListener(OnClickListener onScrollViewClickListener) {
        scvPortraits.setOnClickListener(onScrollViewClickListener);
    }

    public void show(boolean animate) {
        // We use a fading animation for the visibility change
        if (animate) {
            Transition transition = new Fade();
            transition.setDuration(400);
            transition.addTarget(this);
            TransitionManager.beginDelayedTransition((ViewGroup) this.getParent(), transition);
        }
        setVisibility(VISIBLE);
    }

    public void hide() {
        // Hiding the view is always instantaneous
        setVisibility(GONE);
    }

    public void setPortraitsVisible(boolean visible) {
        scvPortraits.setVisibility(visible ? VISIBLE : GONE);
    }

    public void startShineAnimation() {
        stopShineAnimation();

        final int cycleDuration = SHINE_ANIMATION_INTERVAL + SHINE_CYCLE_PAUSE;
        final int pauseDuration = SHINE_CYCLE_PAUSE / 2;
        final boolean[] animationStarted = {false};

        shineAnimator = ValueAnimator.ofInt(0, cycleDuration);
        shineAnimator.setDuration(cycleDuration);
        shineAnimator.setRepeatCount(ValueAnimator.INFINITE);
        shineAnimator.setInterpolator(new LinearInterpolator());

        shineAnimator.addUpdateListener(animation -> {
            long elapsed = animation.getCurrentPlayTime() % cycleDuration;

            // Pause before and after the shine animation
            if (elapsed < pauseDuration || elapsed >= SHINE_ANIMATION_INTERVAL + pauseDuration) {
                animationStarted[0] = false;
                return;
            }

            if (!animationStarted[0]) {
                animationStarted[0] = true;
                fsvShineEffect.playShine();
            }
        });

        shineAnimator.start();
    }

    public void stopShineAnimation() {
        if (shineAnimator != null) {
            fsvShineEffect.stopShine();
            shineAnimator.cancel();
            shineAnimator = null;
        }
    }

    /**
     * Height needed to display {@code visibleRows} rows of portraits (e.g. 1.5) for a view
     * of the given width, without relying on the current layout state.
     */
    public int computeMinHeight(int viewWidthPx, float visibleRows) {
        float density = getResources().getDisplayMetrics().density;
        int spacingPx = (int) (portraitSpacing * density);
        int scrollMarginPx = (int) (4 * density);   // marges de scvPortraits
        int llyPaddingPx = (int) (4 * density);     // padding haut/bas de llyPortraits
        int groupMarginPx = (int) (2 * density);    // marges haut/bas de chaque groupe (getPortraitsGroupLP)

        int frameH = ofvPortraits.getPaddingLeft() + ofvPortraits.getPaddingRight();
        int frameV = ofvPortraits.getPaddingTop() + ofvPortraits.getPaddingBottom();

        int portraitWidth = (viewWidthPx - frameH - 2 * scrollMarginPx
                - 2 * portraitsPerGroup * spacingPx) / portraitsPerGroup;

        // PortraitView est en adjustViewBounds : on mesure une sonde pour obtenir le ratio
        PortraitView probe = new PortraitView(getContext(), null);
        probe.measure(
                MeasureSpec.makeMeasureSpec(portraitWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        );
        int rowHeight = probe.getMeasuredHeight() + 2 * groupMarginPx;

        return Math.round(frameV + 2 * scrollMarginPx + 2 * llyPaddingPx + rowHeight * visibleRows);
    }

    @Override
    protected void onDetachedFromWindow() {
        stopShineAnimation();
        super.onDetachedFromWindow();
    }
}
