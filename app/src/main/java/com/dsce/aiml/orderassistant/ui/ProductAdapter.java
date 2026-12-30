package com.dsce.aiml.orderassistant.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dsce.aiml.orderassistant.R;
import com.dsce.aiml.orderassistant.model.Product;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * RecyclerView adapter displaying Campus Store catalog items in a 2-column editorial grid.
 */
public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    public interface OnProductActionListener {
        void onProductDetailsClicked(Product product);
        void onQuickAddClicked(Product product);
        void onWishlistToggled(Product product, boolean saved);
    }

    private final List<Product> products = new ArrayList<>();
    private final Set<String> wishlistIds = new HashSet<>();
    private final OnProductActionListener listener;

    public ProductAdapter(OnProductActionListener listener) {
        this.listener = listener;
    }

    public void setProducts(List<Product> items) {
        products.clear();
        if (items != null) {
            products.addAll(items);
        }
        notifyDataSetChanged();
    }

    public void setWishlistIds(Set<String> savedIds) {
        wishlistIds.clear();
        if (savedIds != null) {
            wishlistIds.addAll(savedIds);
        }
        notifyDataSetChanged();
    }

    public boolean isWishlisted(String productId) {
        return wishlistIds.contains(productId);
    }

    public void clearWishlist() {
        wishlistIds.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = products.get(position);
        holder.ivProductImage.setImageResource(ProductArtwork.resolveDrawable(product.getId()));
        holder.tvProductName.setText(product.getName());
        holder.tvProductPrice.setText(String.format(Locale.US, "Rs. %.0f", product.getPrice()));

        if (product.getStock() > 0) {
            holder.tvOutOfStockPill.setVisibility(View.GONE);
            holder.tvProductStock.setText(product.getStock() + " in stock");
            holder.tvProductStock.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.status_delivered));
        } else {
            holder.tvOutOfStockPill.setVisibility(View.VISIBLE);
            holder.tvProductStock.setText("Out of stock");
            holder.tvProductStock.setTextColor(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.status_cancelled));
        }

        boolean saved = wishlistIds.contains(product.getId());
        holder.btnWishlist.setImageResource(saved ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);

        holder.btnWishlist.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
                return;
            }
            Product current = products.get(pos);
            boolean nowSaved;
            if (wishlistIds.contains(current.getId())) {
                wishlistIds.remove(current.getId());
                nowSaved = false;
            } else {
                wishlistIds.add(current.getId());
                nowSaved = true;
            }
            notifyItemChanged(pos);
            if (listener != null) {
                listener.onWishlistToggled(current, nowSaved);
            }
        });

        holder.btnOrderProduct.setOnClickListener(v -> {
            if (listener != null) {
                listener.onQuickAddClicked(product);
            }
        });
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onProductDetailsClicked(product);
            }
        });
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivProductImage;
        final TextView tvOutOfStockPill;
        final ImageButton btnWishlist;
        final ImageButton btnOrderProduct;
        final TextView tvProductName;
        final TextView tvProductPrice;
        final TextView tvProductStock;

        ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            ivProductImage = itemView.findViewById(R.id.ivProductImage);
            tvOutOfStockPill = itemView.findViewById(R.id.tvOutOfStockPill);
            btnWishlist = itemView.findViewById(R.id.btnWishlist);
            btnOrderProduct = itemView.findViewById(R.id.btnOrderProduct);
            tvProductName = itemView.findViewById(R.id.tvProductName);
            tvProductPrice = itemView.findViewById(R.id.tvProductPrice);
            tvProductStock = itemView.findViewById(R.id.tvProductStock);
        }
    }
}
