package com.qinmy.campusmarket.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.model.Product;
import com.qinmy.campusmarket.util.DateUtils;
import com.qinmy.campusmarket.util.ImageUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品列表适配器：网格与列表两种布局复用同一套 item_product 布局。
 * 文件：adapter/ProductAdapter.java  类：ProductAdapter
 */
public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductHolder> {

    /** 条目点击与长按回调，由页面决定跳转或弹出删除确认 */
    public interface OnProductActionListener {
        void onItemClick(Product product);

        void onItemLongClick(Product product);
    }

    private final List<Product> data = new ArrayList<>();
    private final OnProductActionListener listener;

    public ProductAdapter(OnProductActionListener listener) {
        this.listener = listener;
    }

    public void setData(List<Product> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProductHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new ProductHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductHolder holder, int position) {
        final Product product = data.get(position);
        holder.tvName.setText(product.getName());
        holder.tvPrice.setText(DateUtils.money(product.getPrice()));
        String condition = product.getConditionLevel() == null ? "" : product.getConditionLevel();
        holder.tvMeta.setText(product.getCategory() + " · " + condition);
        String seller = product.getSellerName() == null ? "匿名同学" : product.getSellerName();
        holder.tvSeller.setText("卖家：" + seller);
        holder.tvStatus.setVisibility(product.getStatus() == Const.STATUS_ON_SALE
                ? View.GONE : View.VISIBLE);
        holder.tvStatus.setText(product.getStatus() == Const.STATUS_SOLD ? "已售出" : "已下架");
        ImageUtils.load(holder.ivCover, product.getCover(), R.drawable.ic_placeholder);

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onItemClick(product);
                }
            }
        });
        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (listener != null) {
                    listener.onItemLongClick(product);
                }
                return true;
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class ProductHolder extends RecyclerView.ViewHolder {
        final ImageView ivCover;
        final TextView tvName;
        final TextView tvPrice;
        final TextView tvMeta;
        final TextView tvSeller;
        final TextView tvStatus;

        ProductHolder(@NonNull View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.iv_cover);
            tvName = itemView.findViewById(R.id.tv_name);
            tvPrice = itemView.findViewById(R.id.tv_price);
            tvMeta = itemView.findViewById(R.id.tv_meta);
            tvSeller = itemView.findViewById(R.id.tv_seller);
            tvStatus = itemView.findViewById(R.id.tv_status);
        }
    }
}
