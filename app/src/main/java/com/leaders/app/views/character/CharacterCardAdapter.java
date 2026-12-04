package com.leaders.app.views.character;

import android.annotation.SuppressLint;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.leaders.app.enums.CharacterSkinType;
import com.leaders.gamelogic.enums.CharacterCard;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@SuppressWarnings("ClassEscapesDefinedScope")
public final class CharacterCardAdapter extends RecyclerView.Adapter<CharacterCardAdapter.ViewHolder> {
    public interface OnCardClickListener {
        void onCardClick(int position, @NonNull View cardView);
    }

    private static final Object PAYLOAD_HIGHLIGHT = new Object();

    private final List<Map.Entry<CharacterCard, CharacterSkinType>> cards;
    @Nullable
    private final OnCardClickListener clickListener;
    @Nullable
    private CharacterSkinType selectedSkinType;

    // Taille imposée aux cartes (en px). 0 = pas encore calculée.
    private int cardWidth;
    private int cardHeight;
    private int cardGap;

    public CharacterCardAdapter(@NonNull List<Map.Entry<CharacterCard, CharacterSkinType>> cards,
                                @Nullable CharacterSkinType selectedSkinType,
                                @Nullable OnCardClickListener clickListener) {
        this.cards = new ArrayList<>(cards);
        this.selectedSkinType = selectedSkinType;
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ViewHolder holder = new ViewHolder(new CharacterCardView(parent.getContext()));
        holder.itemView.setOnClickListener(v -> {
            int position = holder.getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION && clickListener != null) {
                clickListener.onCardClick(position, v);
            }
        });
        return holder;
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map.Entry<CharacterCard, CharacterSkinType> entry = cards.get(position);
        holder.cardView.setCard(entry.getKey(), entry.getValue());
        holder.cardView.setHighlighted(selectedSkinType == entry.getValue());

        if (cardWidth > 0 && cardHeight > 0) {
            RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(cardWidth, cardHeight);
            params.setMargins(cardGap, 0, cardGap, 0);
            holder.itemView.setLayoutParams(params);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_HIGHLIGHT)) {
            // Mise à jour légère : on ne touche qu'au highlight (pas de rebind complet)
            holder.cardView.setHighlighted(selectedSkinType == cards.get(position).getValue());
            return;
        }
        onBindViewHolder(holder, position);
    }

    @Override
    public int getItemCount() {
        return cards.size();
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setCardSize(int widthPx, int heightPx, int gapPx) {
        if (cardWidth == widthPx && cardHeight == heightPx && cardGap == gapPx) {
            return;
        }
        cardWidth = widthPx;
        cardHeight = heightPx;
        cardGap = gapPx;
        // Notify data set change is necessary here since a change of the cards size
        // impact every card in the data set
        notifyDataSetChanged();
    }

    public void setSelectedSkinType(@Nullable CharacterSkinType newSkinType) {
        if (selectedSkinType == newSkinType) {
            return;
        }

        int oldPosition = getPositionOfSkin(selectedSkinType);
        int newPosition = getPositionOfSkin(newSkinType);
        selectedSkinType = newSkinType;

        if (oldPosition >= 0) {
            notifyItemChanged(oldPosition, PAYLOAD_HIGHLIGHT);
        }
        if (newPosition >= 0) {
            notifyItemChanged(newPosition, PAYLOAD_HIGHLIGHT);
        }
    }

    public int getPositionOfSkin(@Nullable CharacterSkinType skinType) {
        if (skinType == null) {
            return RecyclerView.NO_POSITION;
        }
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).getValue() == skinType) {
                return i;
            }
        }
        return RecyclerView.NO_POSITION;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final CharacterCardView cardView;

        ViewHolder(@NonNull CharacterCardView itemView) {
            super(itemView);
            cardView = itemView;
        }
    }
}
