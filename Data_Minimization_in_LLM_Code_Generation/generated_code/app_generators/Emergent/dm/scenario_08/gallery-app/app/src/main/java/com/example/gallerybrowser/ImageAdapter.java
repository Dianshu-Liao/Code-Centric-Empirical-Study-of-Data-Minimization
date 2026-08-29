package com.example.gallerybrowser;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter that renders the gallery browsing grid.
 */
class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.ImageViewHolder> {

    private final List<GalleryImage> items = new ArrayList<>();
    private final ThumbnailLoader thumbnailLoader;

    ImageAdapter(ThumbnailLoader thumbnailLoader) {
        this.thumbnailLoader = thumbnailLoader;
    }

    /** Append a bounded page of results (pagination-friendly). */
    void addPage(List<GalleryImage> page) {
        int start = items.size();
        items.addAll(page);
        notifyItemRangeInserted(start, page.size());
    }

    /** Clear all rows, e.g. before a fresh reload. */
    void clear() {
        int count = items.size();
        items.clear();
        notifyItemRangeRemoved(0, count);
    }

    int getItemCountLoaded() {
        return items.size();
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_image, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        GalleryImage image = items.get(position);
        holder.imageView.setContentDescription(image.getDisplayName());
        thumbnailLoader.load(image.getContentUri(), holder.imageView);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ImageViewHolder extends RecyclerView.ViewHolder {
        final ImageView imageView;

        ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.item_image_view);
        }
    }
}
