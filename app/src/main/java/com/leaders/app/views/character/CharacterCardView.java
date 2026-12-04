package com.leaders.app.views.character;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;

import com.leaders.R;
import com.leaders.app.enums.CharacterSkinType;
import com.leaders.gamelogic.enums.CharacterCard;

public final class CharacterCardView extends ConstraintLayout {
    private static final float DEFAULT_ASPECT_RATIO = 0.67f;
    private static float cachedAspectRatio = 0f;

    private ImageView imvCard;
    private ImageView imvHighlight;
    private TextView txvCardName;

    @NonNull
    private CharacterCard card;
    @NonNull
    private CharacterSkinType skinType;

    public CharacterCardView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public CharacterCardView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(@NonNull Context context) {
        inflate(context, R.layout.view_character_card, this);

        imvCard = findViewById(R.id.imvCard_vwCharacterCard);
        imvHighlight = findViewById(R.id.imvCardHighlight_vwCharacterCard);
        txvCardName = findViewById(R.id.txvCardName_vwCharacterCard);

        imvCard.setBackgroundResource(R.drawable.character_card_bg);

        card = CharacterCard.RoyalGuard;
        skinType = CharacterSkinType.Default;
    }

    public static float getAspectRatio(@NonNull Context context) {
        if (cachedAspectRatio <= 0f) {
            Drawable drawable = ContextCompat.getDrawable(context, R.drawable.character_card_royal_guard);
            if (drawable != null && drawable.getIntrinsicWidth() > 0 && drawable.getIntrinsicHeight() > 0) {
                cachedAspectRatio = (float) drawable.getIntrinsicWidth() / drawable.getIntrinsicHeight();
            } else {
                cachedAspectRatio = DEFAULT_ASPECT_RATIO;
            }
        }
        return cachedAspectRatio;
    }

    public void setCard(@NonNull CharacterCard card, @NonNull CharacterSkinType skinType) {
        this.card = card;
        this.skinType = skinType;

        imvCard.setImageResource(getCardResId(card, skinType));
        txvCardName.setText(skinType.getNameId());
    }

    public void setHighlighted(boolean highlighted) {
        imvHighlight.setVisibility(highlighted ? VISIBLE : GONE);
    }

    private int getCardResId(@NonNull CharacterCard card, @NonNull CharacterSkinType skinType) {
        switch (card) {
            case Illusionist: {
                if (skinType == CharacterSkinType.LaughingMoonSage) {
                    return R.drawable.character_card_illusionist_lms;
                }
                return R.drawable.character_card_illusionist;
            }
            case RoyalGuard: {
                if (skinType == CharacterSkinType.LaughingMoonSage) {
                    return R.drawable.character_card_royal_guard_lms;
                }
                return R.drawable.character_card_royal_guard;
            }
            case Vizier: {
                if (skinType == CharacterSkinType.LaughingMoonSage) {
                    return R.drawable.character_card_vizier_lms;
                }
                return R.drawable.character_card_vizier;
            }
            case Assassin: {
                if (skinType == CharacterSkinType.ShadowOfTheOpalWood) {
                    return R.drawable.character_card_assassin_sotow;
                }
                return R.drawable.character_card_assassin;
            }
            case Wanderer: {
                if (skinType == CharacterSkinType.ShadowOfTheOpalWood) {
                    return R.drawable.character_card_wanderer_sotow;
                }
                return R.drawable.character_card_wanderer;
            }
            case Wisp: {
                if (skinType == CharacterSkinType.ShadowOfTheOpalWood) {
                    return R.drawable.character_card_wisp_sotow;
                }
                return R.drawable.character_card_wisp;
            }
            default: throw new IllegalStateException("No card resource found for card: " + card);
        }
    }

    @NonNull
    public CharacterCard getCard() {
        return card;
    }

    @NonNull
    public CharacterSkinType getSkinType() {
        return skinType;
    }
}