package com.dsce.aiml.orderassistant.ui;

import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dsce.aiml.orderassistant.R;
import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter displaying customer orders with product thumbnails, status badges, and timeline click.
 */
public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.OrderViewHolder> {

    public interface OnOrderActionListener {
        void onOrderAction(Order order, String commandPrefix);
        void onOrderCardClicked(Order order);
    }

    private final List<Order> orders = new ArrayList<>();
    private final OnOrderActionListener listener;

    public OrderAdapter(OnOrderActionListener listener) {
        this.listener = listener;
    }

    public void setOrders(List<Order> items) {
        orders.clear();
        if (items != null) {
            orders.addAll(items);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = orders.get(position);
        holder.ivOrderProductImage.setImageResource(ProductArtwork.resolveDrawable(order.getProductId()));
        holder.tvOrderProduct.setText(order.getProductName());
        holder.tvOrderPrice.setText(String.format(Locale.US, "Rs. %.0f", order.getTotalAmount()));
        String promo = order.getPromoCode().isEmpty() ? "" : " • " + order.getPromoCode();
        holder.tvOrderId.setText(String.format(Locale.US,
                "Order #%s • Qty %d%s", order.getOrderId(), order.getQuantity(), promo));
        holder.tvOrderStatus.setText(order.getStatus().name());
        holder.tvOrderDates.setText(String.format(Locale.US,
                "Placed %s • ETA %s", order.getCreatedDate(), order.getExpectedDeliveryDate()));

        int statusColor = resolveStatusColor(holder.itemView, order.getStatus());
        Drawable bg = holder.tvOrderStatus.getBackground();
        if (bg != null) {
            Drawable wrapped = DrawableCompat.wrap(bg.mutate());
            DrawableCompat.setTint(wrapped, statusColor);
            holder.tvOrderStatus.setBackground(wrapped);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onOrderCardClicked(order);
        });
        holder.btnTrackOrder.setOnClickListener(v -> {
            if (listener != null) listener.onOrderAction(order, "track order ");
        });
        holder.btnCancelOrder.setOnClickListener(v -> {
            if (listener != null) listener.onOrderAction(order, "cancel order ");
        });
        holder.btnRefundOrder.setOnClickListener(v -> {
            if (listener != null) listener.onOrderAction(order, "refund order ");
        });
    }

    private int resolveStatusColor(View view, OrderStatus status) {
        int resId;
        switch (status) {
            case SHIPPED:
                resId = R.color.status_shipped;
                break;
            case DELIVERED:
                resId = R.color.status_delivered;
                break;
            case CANCELLED:
                resId = R.color.status_cancelled;
                break;
            case REFUNDED:
                resId = R.color.status_refunded;
                break;
            case PLACED:
            default:
                resId = R.color.status_placed;
                break;
        }
        return ContextCompat.getColor(view.getContext(), resId);
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivOrderProductImage;
        final TextView tvOrderId;
        final TextView tvOrderStatus;
        final TextView tvOrderProduct;
        final TextView tvOrderPrice;
        final TextView tvOrderDates;
        final MaterialButton btnTrackOrder;
        final MaterialButton btnCancelOrder;
        final MaterialButton btnRefundOrder;

        OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            ivOrderProductImage = itemView.findViewById(R.id.ivOrderProductImage);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvOrderStatus = itemView.findViewById(R.id.tvOrderStatus);
            tvOrderProduct = itemView.findViewById(R.id.tvOrderProduct);
            tvOrderPrice = itemView.findViewById(R.id.tvOrderPrice);
            tvOrderDates = itemView.findViewById(R.id.tvOrderDates);
            btnTrackOrder = itemView.findViewById(R.id.btnTrackOrder);
            btnCancelOrder = itemView.findViewById(R.id.btnCancelOrder);
            btnRefundOrder = itemView.findViewById(R.id.btnRefundOrder);
        }
    }
}
