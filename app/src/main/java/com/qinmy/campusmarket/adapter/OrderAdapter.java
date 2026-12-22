package com.qinmy.campusmarket.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.model.Order;
import com.qinmy.campusmarket.data.model.OrderItem;
import com.qinmy.campusmarket.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 订单列表适配器：列表展示订单号、状态、商品摘要与总额。
 * 文件：adapter/OrderAdapter.java  类：OrderAdapter
 */
public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.OrderHolder> {

    public interface OnOrderActionListener {
        void onOrderClick(Order order);

        void onOrderLongClick(Order order);
    }

    private final List<Order> data = new ArrayList<>();
    private final OnOrderActionListener listener;

    public OrderAdapter(OnOrderActionListener listener) {
        this.listener = listener;
    }

    public void setData(List<Order> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OrderHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order, parent, false);
        return new OrderHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderHolder holder, int position) {
        final Order order = data.get(position);
        holder.tvOrderNo.setText("订单号：" + order.getOrderNo());
        holder.tvStatus.setText(order.getStatusText());
        holder.tvTime.setText(DateUtils.format(order.getCreatedAt()));
        holder.tvTotal.setText("合计 " + DateUtils.money(order.getTotal()));

        StringBuilder summary = new StringBuilder();
        for (OrderItem item : order.getItems()) {
            if (summary.length() > 0) {
                summary.append("；");
            }
            summary.append(item.getProductName()).append(" ×").append(item.getQuantity());
        }
        holder.tvItems.setText(summary.length() == 0 ? "（无明细）" : summary.toString());

        if (order.getStatus() == Const.ORDER_PENDING) {
            holder.tvAction.setText("长按可付款或取消订单");
        } else if (order.getStatus() == Const.ORDER_PAID) {
            holder.tvAction.setText("长按可确认收货");
        } else {
            holder.tvAction.setText("点击查看详情");
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onOrderClick(order);
                }
            }
        });
        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (listener != null) {
                    listener.onOrderLongClick(order);
                }
                return true;
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class OrderHolder extends RecyclerView.ViewHolder {
        final TextView tvOrderNo;
        final TextView tvStatus;
        final TextView tvItems;
        final TextView tvTime;
        final TextView tvTotal;
        final TextView tvAction;

        OrderHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderNo = itemView.findViewById(R.id.tv_order_no);
            tvStatus = itemView.findViewById(R.id.tv_status);
            tvItems = itemView.findViewById(R.id.tv_items);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvTotal = itemView.findViewById(R.id.tv_total);
            tvAction = itemView.findViewById(R.id.tv_action);
        }
    }
}
