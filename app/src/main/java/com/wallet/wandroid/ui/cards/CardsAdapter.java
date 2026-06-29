package com.wallet.wandroid.ui.cards;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.wallet.wandroid.R;
import com.wallet.wandroid.domain.model.Card;
import java.util.ArrayList;
import java.util.List;

public class CardsAdapter extends RecyclerView.Adapter<CardsAdapter.CardViewHolder> {

    public interface OnCardClickListener {
        void onCardClick(Card card);
    }

    private List<Card> cards = new ArrayList<>();
    private final OnCardClickListener listener;

    public CardsAdapter(OnCardClickListener listener) {
        this.listener = listener;
    }

    public void setCards(List<Card> cards) {
        this.cards = cards;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false);
        return new CardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        Card card = cards.get(position);
        holder.bind(card, listener, position);
    }

    @Override
    public int getItemCount() {
        return cards.size();
    }

    static class CardViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvCardName;
        private final TextView tvCardNumber;
        private final TextView tvCardCategory;
        private final TextView tvCardExpiry;
        private final View layoutCardBackground;

        public CardViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCardName = itemView.findViewById(R.id.tvCardName);
            tvCardNumber = itemView.findViewById(R.id.tvCardNumber);
            tvCardCategory = itemView.findViewById(R.id.tvCardCategory);
            tvCardExpiry = itemView.findViewById(R.id.tvCardExpiry);
            layoutCardBackground = itemView.findViewById(R.id.layoutCardBackground);
        }

        public void bind(Card card, OnCardClickListener listener, int position) {
            tvCardName.setText(card.getCardholderName() != null ? card.getCardholderName().toUpperCase() : "");
            tvCardNumber.setText(card.getMaskedNumber());
            if (tvCardCategory != null) {
                tvCardCategory.setText(card.getCardCategory() != null ? card.getCardCategory().toUpperCase() : "DEBIT");
            }
            if (tvCardExpiry != null) {
                String exp = (card.getExpirationMonth() != null ? card.getExpirationMonth() : "MM") 
                        + "/" + (card.getExpirationYear() != null ? card.getExpirationYear() : "YY");
                tvCardExpiry.setText(exp);
            }
            if (layoutCardBackground != null) {
                int bgRes;
                String skin = card.getCardSkin();
                if ("dark".equalsIgnoreCase(skin)) {
                    bgRes = R.drawable.card_gradient_dark;
                } else if ("magenta".equalsIgnoreCase(skin)) {
                    bgRes = R.drawable.card_gradient_magenta;
                } else if ("blue".equalsIgnoreCase(skin)) {
                    bgRes = R.drawable.card_gradient_blue;
                } else {
                    bgRes = R.drawable.card_gradient_purple;
                }
                layoutCardBackground.setBackgroundResource(bgRes);
            }
            itemView.setOnClickListener(v -> listener.onCardClick(card));
        }
    }
}
