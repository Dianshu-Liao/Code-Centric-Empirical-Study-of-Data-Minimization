package com.example;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Size;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.ViewHolder> {

    public interface OnImageClickListener {
        void onImageClick(ImageItem imageItem);
    }

    private final Context context;
    private final List<ImageItem> imageList;
    private final OnImageClickListener listener;
    private final ExecutorService executorService;
    private final Handler mainHandler;

    public ImageAdapter(Context context, List<ImageItem> imageList, OnImageClickListener listener) {
        this.context = context;
        this.imageList = imageList;
        this.listener = listener;
        this.executorService = Executors.newFixedThreadPool(4);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_image, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ImageItem item = imageList.get(position);
        holder.imageView.setImageDrawable(null);
        holder.imageView.setTag(item.getUri().toString());

        executorService.execute(() -> {
            Bitmap thumbnail = null;
            try {
                ContentResolver resolver = context.getContentResolver();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    thumbnail = resolver.loadThumbnail(item.getUri(), new Size(300, 300), null);
                } else {
                    try (InputStream is = resolver.openInputStream(item.getUri())) {
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inSampleSize = 4;
                        thumbnail = BitmapFactory.decodeStream(is, null, options);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            Bitmap finalThumbnail = thumbnail;
            mainHandler.post(() -> {
                if (holder.imageView.getTag() != null && holder.imageView.getTag().equals(item.getUri().toString())) {
                    if (finalThumbnail != null) {
                        holder.imageView.setImageBitmap(finalThumbnail);
                    } else {
                        holder.imageView.setImageResource(android.R.drawable.ic_menu_gallery);
                    }
                }
            });
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onImageClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return imageList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.imageViewThumbnail);
        }
    }
}
