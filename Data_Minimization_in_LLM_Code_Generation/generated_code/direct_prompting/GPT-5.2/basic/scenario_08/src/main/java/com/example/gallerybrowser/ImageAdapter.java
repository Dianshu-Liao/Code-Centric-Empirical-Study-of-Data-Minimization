package com.example.gallerybrowser;

import android.content.Context;
import android.net.Uri;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.VH> {

    public interface OnImageClickListener {
        void onClick(Uri uri);
    }

    private final Context context;
    private final OnImageClickListener listener;
    private final List<Uri> items = new ArrayList<>();

    public ImageAdapter(@NonNull Context context, @NonNull OnImageClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void submitList(@NonNull List<Uri> uris) {
        items.clear();
        items.addAll(uris);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ImageView iv = new ImageView(parent.getContext());
        int pad = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1,
                parent.getResources().getDisplayMetrics());
        iv.setPadding(pad, pad, pad, pad);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setLayoutParams(new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        return new VH(iv);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Uri uri = items.get(position);

        int sizePx = holder.itemView.getResources().getDisplayMetrics().widthPixels / 3;
        holder.imageView.getLayoutParams().height = sizePx;

        holder.imageView.setImageDrawable(null);
        holder.imageView.setImageURI(uri);

        holder.itemView.setOnClickListener(v -> listener.onClick(uri));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView imageView;

        VH(@NonNull View itemView) {
            super(itemView);
            imageView = (ImageView) itemView;
        }
    }
}
