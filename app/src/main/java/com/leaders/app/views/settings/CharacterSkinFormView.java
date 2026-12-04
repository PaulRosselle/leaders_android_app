package com.leaders.app.views.settings;

import android.content.Context;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.leaders.R;
import com.leaders.app.entities.LeadersApplication;
import com.leaders.app.entities.PortraitInfo;
import com.leaders.app.entities.Settings;
import com.leaders.app.enums.CharacterSkinType;
import com.leaders.app.enums.PortraitDisplayMode;
import com.leaders.app.utilities.CharacterCardUtils;
import com.leaders.app.utilities.JsonUtils;
import com.leaders.app.views.character.CharacterCardAdapter;
import com.leaders.app.views.character.CharacterCardView;
import com.leaders.app.views.portrait.PortraitView;
import com.leaders.gamelogic.enums.CharacterCard;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CharacterSkinFormView extends ConstraintLayout {
    private static final float MAX_SCALE_DROP = 0.16f;
    private static final float MAX_ALPHA_DROP = 0.5f;

    // Dimensionnement des cartes
    private static final float CARD_VERTICAL_MARGIN_DP = 6f;
    private static final float CARD_GAP_DP = 6f;
    private static final float MAX_CARD_WIDTH_RATIO = 0.8f;

    @NonNull
    private final LinearLayout llyPortraits;
    @NonNull
    private final RecyclerView rcvCards;
    @NonNull
    private final View btnChoose;

    private final List<PortraitView> portraitViews;
    private final LinearSnapHelper cardSnapHelper;
    private final LinearLayoutManager cardLayoutManager;
    private CharacterCardAdapter cardAdapter;

    private final Settings settings;

    private CharacterCard currentCard;

    private int lastRvWidth;
    private int lastRvHeight;
    private int cardWidth;
    private int cardGap;
    private int lastCenteredPosition = RecyclerView.NO_POSITION;

    public CharacterSkinFormView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        inflate(context, R.layout.view_character_skin_form, this);

        llyPortraits = findViewById(R.id.llyPortraits_vwCharacterSkinForm);
        rcvCards = findViewById(R.id.rcvCards_vwCharacterSkinForm);
        btnChoose = findViewById(R.id.btnChoose_vwCharacterSkinForm);

        portraitViews = new ArrayList<>();
        cardSnapHelper = new LinearSnapHelper();
        cardLayoutManager = new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false);

        settings = ((LeadersApplication) context.getApplicationContext()).getSettings();

        initViews();
        initListeners();
        initDatas();
    }

    private void initViews() {
        initPortraits();
        initCards();
    }

    private void initListeners() {
        setOnClickListener(view -> setVisibility(GONE));
        btnChoose.setOnClickListener(this::onChooseClick);
        findViewById(R.id.vwDialogBg_vwCharacterSkinForm).setOnClickListener(view -> {
            // Dummy listener to intercept the click
        });

        rcvCards.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                updateCardsEffect();
                onCenteredPositionMaybeChanged(recyclerView);
            }
        });

        // Appelé après chaque layout du RecyclerView : taille de l'écran, rotation, nouvel adapter...
        rcvCards.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int height = bottom - top;

            if (width > 0 && height > 0 && (width != lastRvWidth || height != lastRvHeight)) {
                lastRvWidth = width;
                lastRvHeight = height;
                applyCardMetrics(width, height);
            }

            updateCardsEffect();
            updateChooseButtonState();
        });
    }

    private void initDatas() {
        selectPortrait(portraitViews.get(0));
    }

    private void initPortraits() {
        Context context = getContext();

        for (CharacterCard card : CharacterCard.values()) {
            List<CharacterSkinType> skins = CharacterCardUtils.getSkins(card);
            if (skins.size() > 1) {
                PortraitView portraitView = new PortraitView(context, null);
                portraitView.setInfo(new PortraitInfo(
                        card,
                        settings.getCharacterSkin(card),
                        false,
                        PortraitDisplayMode.Hexagonal
                ));
                portraitView.setOnClickListener(this::onPortraitClick);
                portraitViews.add(portraitView);
                llyPortraits.addView(portraitView, getPortraitLayoutParams());
            }
        }
    }

    private void initCards() {
        rcvCards.setLayoutManager(cardLayoutManager);
        rcvCards.setItemAnimator(null);
        cardSnapHelper.attachToRecyclerView(rcvCards);
    }

    private void onPortraitClick(View v) {
        selectPortrait((PortraitView) v);
    }

    private void onChooseClick(View v) {
        View snappedView = cardSnapHelper.findSnapView(cardLayoutManager);
        if (!(snappedView instanceof CharacterCardView)) {
            return;
        }

        CharacterCardView cardView = (CharacterCardView) snappedView;
        selectCardSkin(cardView.getCard(), cardView.getSkinType());
    }

    private void onCardClick(int position, @NonNull View cardView) {
        int[] distance = cardSnapHelper.calculateDistanceToFinalSnap(cardLayoutManager, cardView);
        if (distance != null && distance[0] != 0) {
            rcvCards.smoothScrollBy(distance[0], 0);
        }
    }

    private void selectPortrait(@NonNull PortraitView ptvSelected) {
        for (PortraitView ptvPortrait : portraitViews) {
            ptvPortrait.setAlpha(ptvPortrait == ptvSelected ? 1f : 0.5f);
        }

        currentCard = ptvSelected.getPortraitCard();
        loadCardSkins(currentCard);
    }

    private void selectCardSkin(@NonNull CharacterCard card, @NonNull CharacterSkinType skinType) {
        cardAdapter.setSelectedSkinType(skinType);
        updatePortrait(card, skinType);

        settings.setCharacterSkin(card, skinType);
        JsonUtils.saveSettings(getContext(), settings);

        updateChooseButtonState();
    }

    private void updatePortrait(@NonNull CharacterCard card, @NonNull CharacterSkinType skinType) {
        for (PortraitView ptvPortrait : portraitViews) {
            if (ptvPortrait.getPortraitCard() == card) {
                ptvPortrait.setPortraitSkin(skinType);
                break;
            }
        }
    }

    private void loadCardSkins(@NonNull CharacterCard card) {
        List<CharacterSkinType> skins = CharacterCardUtils.getSkins(card);

        List<Map.Entry<CharacterCard, CharacterSkinType>> cardSkinMap = new ArrayList<>();
        for (CharacterSkinType skinType : skins) {
            cardSkinMap.add(new AbstractMap.SimpleEntry<>(card, skinType));
        }

        CharacterSkinType equippedSkin = settings.getCharacterSkin(card);

        cardAdapter = new CharacterCardAdapter(cardSkinMap, equippedSkin, this::onCardClick);
        if (cardWidth > 0) {
            cardAdapter.setCardSize(cardWidth, getCardHeight(), cardGap);
        }

        lastCenteredPosition = RecyclerView.NO_POSITION;
        rcvCards.setAdapter(cardAdapter);

        int equippedPosition = cardAdapter.getPositionOfSkin(equippedSkin);
        if (equippedPosition != RecyclerView.NO_POSITION) {
            cardLayoutManager.scrollToPositionWithOffset(equippedPosition, 0);
        }
    }

    private int cardHeight;

    private int getCardHeight() {
        return cardHeight;
    }

    private void applyCardMetrics(int rvWidth, int rvHeight) {
        int keptPosition = getCenteredPosition();
        if (keptPosition == RecyclerView.NO_POSITION && cardAdapter != null && currentCard != null) {
            keptPosition = cardAdapter.getPositionOfSkin(settings.getCharacterSkin(currentCard));
        }

        float ratio = CharacterCardView.getAspectRatio(getContext());
        cardGap = dp(CARD_GAP_DP);

        int height = Math.max(1, rvHeight - 2 * dp(CARD_VERTICAL_MARGIN_DP));
        int width = Math.round(height * ratio);

        int maxWidth = Math.round(rvWidth * MAX_CARD_WIDTH_RATIO);
        if (width > maxWidth) {
            width = maxWidth;
            height = Math.round(width / ratio);
        }

        cardWidth = width;
        cardHeight = height;

        int sidePadding = Math.max(0, (rvWidth - width) / 2 - cardGap);
        int verticalPadding = Math.max(0, (rvHeight - height) / 2);
        rcvCards.setPadding(sidePadding, verticalPadding, sidePadding, verticalPadding);

        if (cardAdapter != null) {
            cardAdapter.setCardSize(cardWidth, cardHeight, cardGap);
        }

        if (keptPosition != RecyclerView.NO_POSITION) {
            cardLayoutManager.scrollToPositionWithOffset(keptPosition, 0);
        }
    }

    private void updateCardsEffect() {
        float center = rcvCards.getWidth() / 2f;

        for (int i = 0; i < rcvCards.getChildCount(); i++) {
            View child = rcvCards.getChildAt(i);

            float childCenter = (child.getLeft() + child.getRight()) / 2f;
            float spacing = Math.max(1f, child.getWidth() + 2f * cardGap);
            float normalized = Math.min(Math.abs(center - childCenter) / spacing, 1f);

            float scale = 1f - MAX_SCALE_DROP * normalized;
            child.setScaleX(scale);
            child.setScaleY(scale);
            child.setAlpha(1f - MAX_ALPHA_DROP * normalized);
        }
    }

    private void onCenteredPositionMaybeChanged(@NonNull RecyclerView recyclerView) {
        int position = getCenteredPosition();
        if (position == RecyclerView.NO_POSITION || position == lastCenteredPosition) {
            return;
        }

        boolean isFirst = lastCenteredPosition == RecyclerView.NO_POSITION;
        lastCenteredPosition = position;

        updateChooseButtonState();

        if (!isFirst && recyclerView.getScrollState() != RecyclerView.SCROLL_STATE_IDLE) {
            recyclerView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
    }

    private void updateChooseButtonState() {
        View snappedView = cardSnapHelper.findSnapView(cardLayoutManager);
        if (!(snappedView instanceof CharacterCardView)) {
            return;
        }

        CharacterCardView cardView = (CharacterCardView) snappedView;
        boolean alreadyEquipped = cardView.getSkinType() == settings.getCharacterSkin(cardView.getCard());

        btnChoose.setEnabled(!alreadyEquipped);
        btnChoose.setAlpha(alreadyEquipped ? 0.4f : 1f);
    }

    private int getCenteredPosition() {
        View snappedView = cardSnapHelper.findSnapView(cardLayoutManager);
        if (snappedView == null) {
            return RecyclerView.NO_POSITION;
        }
        return rcvCards.getChildAdapterPosition(snappedView);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams getPortraitLayoutParams() {
        return new LinearLayout.LayoutParams(
                getResources().getDimensionPixelSize(R.dimen.skin_form_portrait_size),
                LinearLayout.LayoutParams.MATCH_PARENT
        );
    }
}
