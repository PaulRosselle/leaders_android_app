package com.leaders.app.views.replay;

import android.content.Context;
import android.transition.Fade;
import android.transition.Transition;
import android.transition.TransitionManager;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.leaders.R;
import com.leaders.app.entities.PortraitInfo;
import com.leaders.app.enums.CharacterSkinType;
import com.leaders.app.enums.PortraitDisplayMode;
import com.leaders.app.utilities.CharacterCardUtils;
import com.leaders.app.utilities.PortraitPanelUtils;
import com.leaders.app.views.portrait.PortraitGroupView;
import com.leaders.app.views.portrait.PortraitView;
import com.leaders.gamelogic.entities.Game;
import com.leaders.gamelogic.enums.CharacterCard;
import com.leaders.gamelogic.enums.GameMode;
import com.leaders.gamelogic.enums.TeamColor;
import com.leaders.gamelogic.queries.SelectableCardsQuery;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public final class ReplayCardsView extends ConstraintLayout {
    private static final int GROUP_MARGIN_TOP = 4;
    private static final int DISCOVERY_PORTRAITS_GROUP_COUNT = 1;
    private static final int DISCOVERY_PORTRAITS_PER_GROUP = 3;
    private static final int DISCOVERY_PORTRAIT_SPACING = 32;
    private static final int DEFAULT_PORTRAITS_GROUP_COUNT = 2;
    private static final int DEFAULT_PORTRAITS_PER_GROUP = 8;
    private static final int DEFAULT_PORTRAIT_SPACING = 2;
    private static final float RECRUITED_PORTRAIT_ALPHA = 0.4f;

    private final ScrollView scvPortraits;
    private final LinearLayout llyPortraits;

    private final List<PortraitView> portraitViews;

    private OnLongClickListener onPortraitLongClickListener;

    private int portraitsPerGroup = DEFAULT_PORTRAITS_PER_GROUP;
    private int portraitSpacing = DEFAULT_PORTRAIT_SPACING;
    private int groupCount = DEFAULT_PORTRAITS_GROUP_COUNT;


    public ReplayCardsView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        portraitViews = new ArrayList<>();

        inflate(context, R.layout.view_recruitable_cards, this);

        scvPortraits = findViewById(R.id.scvPortraits_vwRecruitableCards);
        llyPortraits = findViewById(R.id.llyPortraits_vwRecruitableCards);
    }

    public void initPortraits(@NonNull GameMode gameMode) {
        List<PortraitGroupView> portraitGroups;
        switch (gameMode) {
            case Discovery: portraitGroups = getDiscoveryPortraitGroups(); break;
            case Strategist:
            case Puzzle:
                portraitGroups = getDefaultPortraitGroups(); break;
            default: throw new IllegalStateException("No portrait update possible for game mode: " + gameMode);
        }
        boolean discovery = gameMode == GameMode.Discovery;
        portraitsPerGroup = discovery ? DISCOVERY_PORTRAITS_PER_GROUP : DEFAULT_PORTRAITS_PER_GROUP;
        portraitSpacing = discovery ? DISCOVERY_PORTRAIT_SPACING : DEFAULT_PORTRAIT_SPACING;
        groupCount = portraitGroups.size();

        llyPortraits.removeAllViews();
        portraitViews.clear();

        for (PortraitGroupView pgvGroup : portraitGroups) {
            llyPortraits.addView(pgvGroup, getPortraitsGroupLayoutParams());
            portraitViews.addAll(pgvGroup.getPortraits());
        }

        updatePortraitsScrollView();
    }

    public void updatePortraits(@NonNull Game game, @NonNull GameMode gameMode) {
        switch (gameMode) {
            case Discovery: updateDiscoveryPortraits(game); break;
            case Strategist:
            case Puzzle:
                updateDefaultPortraits(game, gameMode); break;
            default: throw new IllegalStateException("No portrait update possible for game mode: " + gameMode);
        }
    }

    private List<PortraitGroupView> getDiscoveryPortraitGroups() {
        return getPortraitGroups(
                DISCOVERY_PORTRAITS_GROUP_COUNT,
                DISCOVERY_PORTRAITS_PER_GROUP,
                DISCOVERY_PORTRAIT_SPACING
        );
    }

    private List<PortraitGroupView> getDefaultPortraitGroups() {
        return getPortraitGroups(
                DEFAULT_PORTRAITS_GROUP_COUNT,
                DEFAULT_PORTRAITS_PER_GROUP,
                DEFAULT_PORTRAIT_SPACING
        );
    }

    private void updateDiscoveryPortraits(@NonNull Game game) {
        List<CharacterCard> portraitsCards = SelectableCardsQuery.getAvailableCards(game, GameMode.Discovery);

        if (portraitsCards.size() != portraitViews.size()) {
            throw new IllegalStateException("Portraits count not matching cards count");
        }

        CharacterCardUtils.sort(getContext(), portraitsCards);

        for (int i = 0; i < portraitViews.size(); i++) {
            PortraitView ptvPortrait = portraitViews.get(i);
            ptvPortrait.setPortraitCard(portraitsCards.get(i));
        }
    }

    private void updateDefaultPortraits(@NonNull Game game, @NonNull GameMode gameMode) {
        List<PortraitInfo> availableCardsInfos = getAvailableCardsInfos(game, gameMode);
        List<PortraitInfo> recruitedCardsInfos = getRecruitedCardsInfos(game);
        List<PortraitInfo> bannedCardsInfos = getBanishedCardsInfos(game);

        List<PortraitInfo> portraitsInfos = new ArrayList<>();
        portraitsInfos.addAll(availableCardsInfos);
        portraitsInfos.addAll(recruitedCardsInfos);
        portraitsInfos.addAll(bannedCardsInfos);

        if (portraitsInfos.size() != portraitViews.size()) {
            throw new IllegalStateException(
                    "Portraits count (" + portraitViews.size() +
                            ") not matching infos count (" + portraitsInfos.size() + ")");
        }

        sortInfos(portraitsInfos);

        for (int i = 0; i < portraitViews.size(); i++) {
            PortraitView ptvPortrait = portraitViews.get(i);
            PortraitInfo info = portraitsInfos.get(i);
            ptvPortrait.setInfo(info);
            ptvPortrait.setAlpha(recruitedCardsInfos.contains(info) ? RECRUITED_PORTRAIT_ALPHA : 1f);
        }
    }

    private List<PortraitGroupView> getPortraitGroups(int portraitsGroupCount,
                                                      int portraitsPerGroup,
                                                      int portraitsSpacing) {
        List<PortraitGroupView> portraitGroups = new ArrayList<>();

        for (int i = 0; i < portraitsGroupCount; i++) {
            // We fill out every portrait as Nemesis just for initialization
            ArrayList<PortraitInfo> portraitsInfos = new ArrayList<>();
            for (int j = 0; j < portraitsPerGroup; j++) {
                portraitsInfos.add(new PortraitInfo(
                        CharacterCard.Nemesis,
                        CharacterSkinType.Default,
                        false,
                        PortraitDisplayMode.Hexagonal
                ));
            }

            PortraitGroupView pgvGroup = new PortraitGroupView(getContext(), portraitsInfos, portraitsPerGroup);

            pgvGroup.setPortraitsLongClickListener(onPortraitLongClickListener);
            pgvGroup.setPortraitSpacing(portraitsSpacing);

            portraitGroups.add(pgvGroup);
        }

        return portraitGroups;
    }

    private LinearLayout.LayoutParams getPortraitsGroupLayoutParams() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        );

        layoutParams.topMargin = (int) (GROUP_MARGIN_TOP * getResources().getDisplayMetrics().density);
        layoutParams.weight = 1;

        return layoutParams;
    }

    private void updatePortraitsScrollView() {
        LayoutParams params = (LayoutParams) scvPortraits.getLayoutParams();

        int availableHeight = scvPortraits.getMeasuredHeight();
        if (availableHeight <= 0) {
            scvPortraits.post(this::updatePortraitsScrollView);
            return;
        }

        int portraitsHeight = llyPortraits.getMeasuredHeight();

        if (portraitsHeight <= availableHeight) {
            // The whole portraits linear layout fits on screen.
            // Let the ScrollView have its natural width and center it.
            params.height = LayoutParams.WRAP_CONTENT;

        } else {
            // The portraits linear layout is wider than the screen.
            // Make the ScrollView fill the available width so it can scroll.
            params.height = LayoutParams.MATCH_CONSTRAINT;

        }

        scvPortraits.setLayoutParams(params);
    }

    private void sortInfos(@NonNull List<PortraitInfo> portraitInfos) {
        List<PortraitInfo> sortedInfos = new ArrayList<>();

        List<CharacterCard> allCards = new ArrayList<>(Arrays.asList(CharacterCard.values()));
        CharacterCardUtils.sort(getContext(), allCards);

        for (CharacterCard card : allCards) {
            Optional<PortraitInfo> matchingInfo = portraitInfos.stream()
                    .filter(info -> info.getCard() == card)
                    .findFirst();

            matchingInfo.ifPresent(sortedInfos::add);
        }

        portraitInfos.clear();
        portraitInfos.addAll(sortedInfos);
    }
    private List<PortraitInfo> getAvailableCardsInfos(@NonNull Game game, @NonNull GameMode gameMode) {
        List<PortraitInfo> availableCardsInfos = new ArrayList<>();

        for (CharacterCard availableCard : SelectableCardsQuery.getAvailableCards(game, gameMode)) {
            availableCardsInfos.add(new PortraitInfo(
                    availableCard,
                    CharacterSkinType.Default,
                    false,
                    PortraitDisplayMode.Hexagonal
            ));
        }

        return availableCardsInfos;
    }

    private List<PortraitInfo> getRecruitedCardsInfos(@NonNull Game game) {
        List<PortraitInfo> recruitedCardsInfos = new ArrayList<>();

        for (TeamColor teamColor : TeamColor.values()) {
            for (CharacterCard recruitedCard : game.getRecruitedCards(teamColor)) {
                recruitedCardsInfos.add(new PortraitInfo(
                        recruitedCard,
                        CharacterSkinType.Default,
                        false,
                        PortraitDisplayMode.Hexagonal
                ));
            }
        }

        return recruitedCardsInfos;
    }

    private List<PortraitInfo> getBanishedCardsInfos(@NonNull Game game) {
        List<PortraitInfo> banishedCardsInfos = new ArrayList<>();

        for (TeamColor teamColor : TeamColor.values()) {
            for (CharacterCard banishedCard : game.getBanishedCards(teamColor)) {
                banishedCardsInfos.add(new PortraitInfo(
                        banishedCard,
                        CharacterSkinType.Default,
                        true,
                        PortraitDisplayMode.Hexagonal,
                        teamColor,
                        null
                ));
            }
        }

        return banishedCardsInfos;
    }

    public void setOnCardPortraitLongClick(@Nullable OnLongClickListener onLongClickListener) {
        this.onPortraitLongClickListener = onLongClickListener;
        for (int i = 0; i < llyPortraits.getChildCount(); i++) {
            ((PortraitGroupView) llyPortraits.getChildAt(i))
                    .setPortraitsLongClickListener(onLongClickListener);
        }
    }

    public int computeMinHeight(int viewWidthPx, float visibleRows) {
        float d = getResources().getDisplayMetrics().density;
        View frame = findViewById(R.id.ornateFrameView);
        int frameH = frame.getPaddingLeft() + frame.getPaddingRight();
        int frameV = frame.getPaddingTop() + frame.getPaddingBottom();

        int rowWidth = viewWidthPx - frameH - Math.round(8 * d);
        int row = PortraitPanelUtils.computeRowHeight(getContext(), rowWidth,
                portraitsPerGroup, portraitSpacing, GROUP_MARGIN_TOP, 0,
                PortraitDisplayMode.Hexagonal);

        float rows = Math.min(visibleRows, groupCount);

        return frameV + Math.round(10 * d) + Math.round(row * rows);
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
}
