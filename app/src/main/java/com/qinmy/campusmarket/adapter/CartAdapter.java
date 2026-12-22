package com.qinmy.campusmarket.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.data.model.CartItem;
import com.qinmy.campusmarket.util.DateUtils;
import com.qinmy.campusmarket.util.ImageUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 购物车适配器：数量增减、单选勾选、删除。
 * 文件：adapter/CartAdapter.java  类：CartAdapter
 */
public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartHolder> {

    public interface OnCartActionListener {
        void onQuantityChanged(CartItem item, int newQuantity);

        void onDelete(CartItem item);

        void onCheckedChanged();
    }

    private final List<CartItem> data = new ArrayList<>();
    private final OnCartActionListener listener;

    public CartAdapter(OnCartActionListener listener) {
        this.listener = listener;
    }

    public void setData(List<CartItem> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    public List<CartItem> getCheckedItems() {
        List<CartItem> checked = new ArrayList<>();
        for (CartItem item : data) {
            if (item.isChecked()) {
                checked.add(item);
            }
        }
        return checked;
    }

    public double getCheckedTotal() {
        double total = 0;
        for (CartItem item : data) {
            if (item.isChecked()) {
                total += item.getSubtotal();
            }
        }
        return total;
    }

    public boolean isAllChecked() {
        if (data.isEmpty()) {
            return false;
        }
        for (CartItem item : data) {
            if (!item.isChecked()) {
                return false;
            }
        }
        return true;
    }

    public void setAllChecked(boolean checked) {
        for (CartItem item : data) {
            item.setChecked(checked);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CartHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cart, parent, false);
        return new CartHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartHolder holder, int position) {
        final CartItem item = data.get(position);
        holder.tvName.setText(item.getProductName());
        holder.tvPrice.setText(DateUtils.money(item.getPrice()));
        holder.tvQuantity.setText(String.valueOf(item.getQuantity()));
        ImageUtils.load(holder.ivCover, item.getCover(), R.drawable.ic_placeholder);

        holder.cbItem.setOnCheckedChangeListener(null);
        holder.cbItem.setChecked(item.isChecked());
        holder.cbItem.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                item.setChecked(isChecked);
                if (listener != null) {
                    listener.onCheckedChanged();
                }
            }
        });
        holder.tvMinus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int newQuantity = item.getQuantity() - 1;
                if (newQuantity < 1) {
                    if (listener != null) {
                        listener.onDelete(item);
                    }
                    return;
                }
                if (listener != null) {
                    listener.onQuantityChanged(item, newQuantity);
                }
            }
        });
        holder.tvPlus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onQuantityChanged(item, item.getQuantity() + 1);
                }
            }
        });
        holder.tvDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onDelete(item);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class CartHolder extends RecyclerView.ViewHolder {
        final CheckBox cbItem;
        final ImageView ivCover;
        final TextView tvName;
        final TextView tvPrice;
        final TextView tvQuantity;
        final TextView tvMinus;
        final TextView tvPlus;
        final TextView tvDelete;

        CartHolder(@NonNull View itemView) {
            super(itemView);
            cbItem = itemView.findViewById(R.id.cb_item);
            ivCover = itemView.findViewById(R.id.iv_cover);
            tvName = itemView.findViewById(R.id.tv_name);
            tvPrice = itemView.findViewById(R.id.tv_price);
            tvQuantity = itemView.findViewById(R.id.tv_quantity);
            tvMinus = itemView.findViewById(R.id.tv_minus);
            tvPlus = itemView.findViewById(R.id.tv_plus);
            tvDelete = itemView.findViewById(R.id.tv_delete);
        }
    }
}
