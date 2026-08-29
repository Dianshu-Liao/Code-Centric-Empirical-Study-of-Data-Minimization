package com.example.gallerybrowser;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.util.Log;
import android.util.Size;
import android.widget.ImageView;

import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lightweight, self-contained thumbnail loader.
 *
 * We deliberately avoid third-party image loaders (Glide, Picasso, Coil, etc.)
 * to eliminate any embedded-SDK data collection and to keep the dependency
 * footprint minimal. Decoding runs on a small background pool with a memory
 * cache; no bitmaps are ever written to disk (nothing reconstructible is
 * persisted).
 */
final class ThumbnailLoader {

    private static final String TAG = "ThumbnailLoader";
    private static final int TARGET_PX = 256;

    private final ContentResolver resolver;
    private final ExecutorService executor;
    private final Handler mainHandler;
    private final LruCache<String, Bitmap> memoryCache;

    ThumbnailLoader(ContentResolver resolver) {
        this.resolver = resolver;
        this.executor = Executors.newFixedThreadPool(3);
        this.mainHandler = new Handler(Looper.getMainLooper());

        int maxKb = (int) (Runtime.getRuntime().maxMemory() / 1024);
        int cacheKb = maxKb / 8;
        this.memoryCache = new LruCache<String, Bitmap>(cacheKb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
    }

    void load(final Uri uri, final ImageView target) {
        final String key = uri.toString();
        // Tag the view so recycled rows discard stale results.
        target.setTag(key);

        Bitmap cached = memoryCache.get(key);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }
        target.setImageBitmap(null);

        executor.execute(() -> {
            final Bitmap bitmap = decode(uri);
            if (bitmap == null) {
                return;
            }
            memoryCache.put(key, bitmap);
            mainHandler.post(() -> {
                if (key.equals(target.getTag())) {
                    target.setImageBitmap(bitmap);
                }
            });
        });
    }

    private Bitmap decode(Uri uri) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Scoped, size-bounded thumbnail request (no full-resolution decode).
                return resolver.loadThumbnail(uri, new Size(TARGET_PX, TARGET_PX), null);
            }
            return decodeSampled(uri);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Thumbnail decode failed: " + e.getClass().getSimpleName());
            }
            return null;
        }
    }

    private Bitmap decodeSampled(Uri uri) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = resolver.openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }

        int sample = 1;
        int halfW = bounds.outWidth / 2;
        int halfH = bounds.outHeight / 2;
        while (halfW / sample >= TARGET_PX && halfH / sample >= TARGET_PX) {
            sample *= 2;
        }

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        try (InputStream in = resolver.openInputStream(uri)) {
            return BitmapFactory.decodeStream(in, null, opts);
        }
    }

    /** Release worker threads and cached bitmaps (called from Activity.onDestroy). */
    void shutdown() {
        executor.shutdownNow();
        memoryCache.evictAll();
    }
}
