package com.galleryviewer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * RecyclerView adapter that loads image thumbnails from file paths
 * using background decoding with inSampleSize to avoid OOM.
 *
 * Data minimization: only the file path (String) is held in memory.
 * No EXIF or metadata beyond what is needed for display is loaded.
 */
public class GalleryAdapter extends RecyclerView.Adapter<GalleryAdapter.ViewHolder> {

    private static final String TAG = "GalleryAdapter";
    private static final int THUMBNAIL_MAX_DIMENSION = 300;

    private final List<String> imagePaths = new ArrayList<>();
    private final ExecutorService decoderExecutor = Executors.newFixedThreadPool(4);
    private final OnImageClickListener clickListener;

    public interface OnImageClickListener {
        void onImageClick(String imagePath);
    }

    public GalleryAdapter(@NonNull OnImageClickListener clickListener) {
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_gallery_image, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String path = imagePaths.get(position);
        holder.bind(path);
    }

    @Override
    public int getItemCount() {
        return imagePaths.size();
    }

    /**
     * Replace the dataset and redraw. Called after a new MediaStore query.
     */
    public void setImagePaths(@NonNull List<String> paths) {
        imagePaths.clear();
        imagePaths.addAll(paths);
        notifyDataSetChanged();
    }

    /**
     * Release the decoder thread pool when the adapter is no longer needed.
     */
    public void shutdown() {
        decoderExecutor.shutdownNow();
    }

    // ---------- ViewHolder ----------

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView thumbnail;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            thumbnail = itemView.findViewById(R.id.image_thumbnail);

            itemView.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && pos < imagePaths.size()) {
                    clickListener.onImageClick(imagePaths.get(pos));
                }
            });
        }

        void bind(String path) {
            // Set placeholder immediately
            thumbnail.setImageBitmap(null);

            decoderExecutor.execute(() -> {
                Bitmap bitmap = decodeSampledBitmap(path, THUMBNAIL_MAX_DIMENSION, THUMBNAIL_MAX_DIMENSION);
                if (bitmap != null) {
                    thumbnail.post(() -> {
                        // Guard: only set if the ViewHolder still references this path
                        int pos = getBindingAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION && pos < imagePaths.size()
                                && imagePaths.get(pos).equals(path)) {
                            thumbnail.setImageBitmap(bitmap);
                        } else {
                            bitmap.recycle();
                        }
                    });
                }
            });
        }
    }

    /**
     * Decodes a bitmap with inSampleSize to limit memory use.
     * Never logs the file path in release builds.
     */
    @NonNull
    private static Bitmap decodeSampledBitmap(@NonNull String path, int reqWidth, int reqHeight) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);

        options.inSampleSize = calculateInSampleSize(options.outWidth, options.outHeight, reqWidth, reqHeight);
        options.inJustDecodeBounds = false;

        try {
            return BitmapFactory.decodeFile(path, options);
        } catch (OutOfMemoryError | Exception e) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Failed to decode thumbnail");
            }
            return null;
        }
    }

    private static int calculateInSampleSize(int rawWidth, int rawHeight, int reqWidth, int reqHeight) {
        int inSampleSize = 1;
        if (rawHeight > reqHeight || rawWidth > reqWidth) {
            int halfHeight = rawHeight / 2;
            int halfWidth = rawWidth / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}
