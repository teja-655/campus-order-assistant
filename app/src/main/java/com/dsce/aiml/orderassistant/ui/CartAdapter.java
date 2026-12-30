package com.dsce.aiml.orderassistant.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dsce.aiml.orderassistant.R;
import com.dsce.aiml.orderassistant.model.CartItem;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter displaying items inside the Shopping Bag bottom sheet.
 */
public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    public interface OnCartQuantityListener {
        void onQuantityChanged(CartItem item, int newQty);
    }

    private final List<CartItem> items = new ArrayList<>();
    private final OnCartQuantityListener listener;

    public CartAdapter(OnCartQuantityListener listener) {
        this.listener = listener;
    }

    public void setItems(List<CartItem> cartItems) {
        items.clear();
        if (cartItems != null) {
            items.addAll(cartItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cart, parent, false);
        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        CartItem item = items.get(position);
        holder.ivCartItemImage.setImageResource(ProductArtwork.resolveDrawable(item.getProduct().getId()));
        holder.tvCartItemName.setText(item.getProduct().getName());
        holder.tvCartItemPrice.setText(String.format(Locale.US,
                "Rs. %.0f each • Subtotal Rs. %.0f",
                item.getProduct().getPrice(), item.getSubtotal()));
        holder.tvCartItemQty.setText(String.valueOf(item.getQuantity()));

        holder.btnCartMinus.setOnClickListener(v -> {
            if (listener != null) {
                listener.onQuantityChanged(item, item.getQuantity() - 1);
            }
        });
        holder.btnCartPlus.setOnClickListener(v -> {
            if (listener != null) {
                listener.onQuantityChanged(item, item.getQuantity() + 1);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class CartViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivCartItemImage;
        final TextView tvCartItemName;
        final TextView tvCartItemPrice;
        final TextView tvCartItemQty;
        final MaterialButton btnCartMinus;
        final MaterialButton btnCartPlus;

        CartViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCartItemImage = itemView.findViewById(R.id.ivCartItemImage);
            tvCartItemName = itemView.findViewById(R.id.tvCartItemName);
            tvCartItemPrice = itemView.findViewById(R.id.tvCartItemPrice);
            tvCartItemQty = itemView.findViewById(R.id.tvCartItemQty);
            btnCartMinus = itemView.findViewById(R.id.btnCartMinus);
            btnCartPlus = itemView.findViewById(R.id.btnCartPlus);
        }
    }
}
