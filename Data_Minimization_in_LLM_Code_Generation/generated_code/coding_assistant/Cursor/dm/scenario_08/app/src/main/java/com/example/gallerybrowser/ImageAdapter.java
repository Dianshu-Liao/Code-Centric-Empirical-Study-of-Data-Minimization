package com.example.gallerybrowser;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.util.Size;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.ImageViewHolder> {

    private final List<ImageItem> items = new ArrayList<>();

    public void submitList(List<ImageItem> imageItems) {
        items.clear();
        items.addAll(imageItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_image, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        ImageItem item = items.get(position);
        holder.textImageName.setText(item.getName());
        holder.imageThumbnail.setImageDrawable(new ColorDrawable(Color.LTGRAY));

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                holder.imageThumbnail.setImageBitmap(
                        holder.itemView.getContext().getContentResolver()
                                .loadThumbnail(item.getContentUri(), new Size(240, 240), null)
                );
            } else {
                holder.imageThumbnail.setImageURI(item.getContentUri());
            }
        } catch (Exception ignored) {
            holder.imageThumbnail.setImageDrawable(new ColorDrawable(Color.LTGRAY));
        }

        holder.itemView.setOnClickListener(view -> {
            Intent intent = new Intent(view.getContext(), ImageViewerActivity.class);
            intent.putExtra(ImageViewerActivity.EXTRA_IMAGE_URI, item.getContentUri().toString());
            intent.putExtra(ImageViewerActivity.EXTRA_IMAGE_NAME, item.getName());
            view.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ImageViewHolder extends RecyclerView.ViewHolder {
        private final ImageView imageThumbnail;
        private final TextView textImageName;

        ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            imageThumbnail = itemView.findViewById(R.id.imageThumbnail);
            textImageName = itemView.findViewById(R.id.textImageName);
        }
    }
}
