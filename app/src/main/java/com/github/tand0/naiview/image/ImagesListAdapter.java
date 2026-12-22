package com.github.tand0.naiview.image;

import com.github.tand0.naiview.adapter.UriEtc;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.LruCache;
import android.util.Size;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import com.github.tand0.naiview.R;

/**
 * images list adapter.
 * <p>
 * The MediaStore query and the thumbnail are loaded lazily in background threads,
 * only for rows which are actually displayed, and are cached.
 * getView() itself never accesses the ContentResolver.
 * </p>
 * @author T.Ando
 * @param <T> for item
 */
public class ImagesListAdapter<T extends UriEtc> extends ArrayAdapter<T> {

    /** thumbnail size */
    private static final Size THUMBNAIL_SIZE = new Size(96, 96);

    /** number of background threads */
    private static final int THREAD_COUNT = 2;

    /** projection for the row information */
    private static final String[] PROJECTION = new String[]{
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.TITLE,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.DATA
    };

    /**
     * row text information
     * @param title title
     * @param subTitle date / size / resolution
     */
    private record RowInfo(String title, String subTitle) {
    }

    /** view holder (set to the row view's tag) */
    private static class ViewHolder {
        /** thumbnail view */
        ImageView thumbnail;
        /** title view (file path) */
        TextView title;
        /** sub title view (date / size / resolution) */
        TextView subTitle;
        /** uri currently displayed by this row; read from background threads */
        volatile Uri boundUri;
    }

    /** cache for row information (LruCache is thread safe) */
    private final LruCache<Uri, RowInfo> infoCache = new LruCache<>(1000);

    /** cache for thumbnails, limited by bytes (8MB) */
    private final LruCache<Uri, Bitmap> thumbnailCache = new LruCache<>(8 * 1024 * 1024) {
        @Override
        protected int sizeOf(Uri key, Bitmap value) {
            return value.getByteCount();
        }
    };

    /**
     * background threads.
     * The queue is LIFO, so the rows requested last (= currently visible) are loaded first.
     */
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(
            THREAD_COUNT, THREAD_COUNT, 0L, TimeUnit.MILLISECONDS,
            new LinkedBlockingDeque<>() {
                @Override
                public boolean offer(Runnable runnable) {
                    return super.offerFirst(runnable);
                }
            });

    /** main thread handler */
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** content resolver */
    private final ContentResolver contentResolver;

    /**
     * This is constructor.
     * @param context activity object
     * @param resource resource
     */
    public ImagesListAdapter(@NonNull Context context, int resource) {
        super(context, resource);
        this.contentResolver = context.getContentResolver();
    }

    /**
     * stop background threads. Call from the activity's onDestroy().
     */
    public void shutdown() {
        executor.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
    }

    /**
     * @param position The position of the item within the adapter's data set of the item whose view
     *        we want.
     * @param view The old view to reuse, if possible. Note: You should check that this view
     *        is non-null and of an appropriate type before using. If it is not possible to convert
     *        this view to display the correct data, this method can create a new view.
     *        Heterogeneous lists can specify their number of view types, so that this View is
     *        always of the right type (see {@link #getViewTypeCount()} and
     *        {@link #getItemViewType(int)}).
     * @param parent The parent that this view will eventually be attached to
     * @return view
     */
    @NonNull
    @Override
    public View getView(int position, View view, @NonNull ViewGroup parent) {
        ViewHolder holder;
        if ((view == null) || !(view.getTag() instanceof ViewHolder)) {
            LayoutInflater inflater = LayoutInflater.from(this.getContext());
            view = inflater.inflate(R.layout.raw_images, parent, false);
            holder = new ViewHolder();
            holder.thumbnail = view.findViewById(R.id.thumbnail);
            holder.title = view.findViewById(R.id.thumbnail_p1);
            holder.subTitle = view.findViewById(R.id.thumbnail_p2);
            view.setTag(holder);
        } else {
            holder = (ViewHolder) view.getTag();
        }
        //
        UriEtc etc = this.getItem(position);
        final Uri uri = (etc == null) ? null : etc.uri;
        holder.boundUri = uri;
        //
        // show cached data immediately (or clear the recycled row)
        boolean loaded = bind(holder, uri);
        if ((uri != null) && !loaded) {
            requestLoad(holder, uri);
        }
        return view;
    }

    /**
     * set cached data to the row
     * @param holder row
     * @param uri image uri
     * @return true if both information and thumbnail were cached
     */
    private boolean bind(ViewHolder holder, Uri uri) {
        RowInfo info = (uri == null) ? null : infoCache.get(uri);
        Bitmap bitmap = (uri == null) ? null : thumbnailCache.get(uri);
        if (holder.title != null) {
            holder.title.setText((info == null) ? "" : info.title());
        }
        if (holder.subTitle != null) {
            holder.subTitle.setText((info == null) ? "" : info.subTitle());
        }
        if (holder.thumbnail != null) {
            holder.thumbnail.setImageBitmap(bitmap);
        }
        return (info != null) && (bitmap != null);
    }

    /**
     * load the row data in background
     * @param holder row
     * @param uri image uri
     */
    private void requestLoad(ViewHolder holder, Uri uri) {
        if (executor.isShutdown()) {
            return;
        }
        executor.execute(() -> {
            // skip rows which were scrolled out / recycled before this task started
            if (!uri.equals(holder.boundUri)) {
                return;
            }
            if (infoCache.get(uri) == null) {
                infoCache.put(uri, queryRowInfo(uri));
            }
            if (!uri.equals(holder.boundUri)) {
                return;
            }
            if (thumbnailCache.get(uri) == null) {
                try {
                    Bitmap bitmap = contentResolver.loadThumbnail(uri, THUMBNAIL_SIZE, null);
                    thumbnailCache.put(uri, bitmap);
                } catch (IOException | RuntimeException e) {
                    // NONE (shown without thumbnail)
                }
            }
            mainHandler.post(() -> {
                if (uri.equals(holder.boundUri)) {
                    bind(holder, uri);
                }
            });
        });
    }

    /**
     * query row information from MediaStore (background thread)
     * @param uri image uri
     * @return row information
     */
    @NonNull
    private RowInfo queryRowInfo(Uri uri) {
        String title = "title";
        StringBuilder subTitle = new StringBuilder();
        try (Cursor cursor = contentResolver.query(uri, PROJECTION, null, null, null)) {
            if ((cursor != null) && cursor.moveToFirst()) {
                int dateColumn = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED);
                if (0 <= dateColumn) {
                    long milliSeconds = cursor.getLong(dateColumn) * 1000L;
                    DateFormat formatter = new SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault());
                    subTitle.append(formatter.format(new Date(milliSeconds)));
                }
                //
                int sizeColumn = cursor.getColumnIndex(MediaStore.Images.Media.SIZE);
                if (0 <= sizeColumn) {
                    long size = cursor.getLong(sizeColumn);
                    subTitle.append(" / ").append(String.format(Locale.getDefault(), "%,d", size)).append("byte");
                }
                //
                int widthColumn = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH);
                int heightColumn = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT);
                if ((0 <= widthColumn) && (0 <= heightColumn)) {
                    long width = cursor.getLong(widthColumn);
                    long height = cursor.getLong(heightColumn);
                    subTitle.append(" / ").append(width).append("x").append(height);
                }
                //
                int dataColumn = cursor.getColumnIndex(MediaStore.Images.Media.DATA);
                String data = (dataColumn < 0) ? null : cursor.getString(dataColumn);
                if (data != null) {
                    title = data;
                } else {
                    int titleColumn = cursor.getColumnIndex(MediaStore.Images.Media.TITLE);
                    String t = (titleColumn < 0) ? null : cursor.getString(titleColumn);
                    title = (t == null) ? "base image" : t;
                }
            }
        } catch (RuntimeException e) {
            // NONE (e.g. the image was deleted)
        }
        return new RowInfo(title, subTitle.toString());
    }
}
