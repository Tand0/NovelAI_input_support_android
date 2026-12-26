package com.github.tand0.naiview.explorer;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.tand0.naiview.MyApplication;
import com.github.tand0.naiview.R;
import com.github.tand0.naiview.adapter.UriEtc;
import com.github.tand0.naiview.databinding.ActivityExplorerBinding;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Explorer mode. Shows the folders of the shared storage as a tree, with the images and
 * the music in each folder. An image opens {@link com.github.tand0.naiview.image.ImageActivity},
 * a music file opens {@link MusicActivity}.
 * The files come from the media store, so only folders with images or music are shown.
 */
public class ExplorerActivity extends AppCompatActivity {
    /** key of the expanded folders in the saved state */
    private static final String STATE_EXPANDED = "expanded";

    /** permissions to read the images and the music */
    private static final String[] PERMISSIONS = {
            android.Manifest.permission.READ_MEDIA_IMAGES,
            android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            android.Manifest.permission.READ_MEDIA_AUDIO
    };

    /** binding */
    private ActivityExplorerBinding binding;
    /** thread to read the media store */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    /** keys of the expanded folders */
    private final Set<String> expanded = new HashSet<>();
    /** the tree (empty until loaded) */
    private MediaTree tree = new MediaTree();
    /** rows shown in the list */
    private final List<MediaTree.Row> rows = new ArrayList<>();
    /** adapter of the list */
    private final RowAdapter adapter = new RowAdapter();
    /** uri of the highlighted music (the current music of the player), null if none */
    private Uri highlightedUri = null;
    /** row to scroll to after the rows are updated (-1 for none) */
    private int pendingScrollPosition = -1;
    /** true after the first load, to expand the volumes only once */
    private boolean loadedOnce = false;

    /** launcher of the permission request */
    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            result -> onPermissionResult());

    /**
     * on create
     * @param savedInstanceState saved state (expanded folders)
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityExplorerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
        binding.list.setLayoutManager(new LinearLayoutManager(this));
        binding.list.setAdapter(adapter);
        // highlight the current music, also when it changes while this screen is shown
        MusicPlayer player = ((MyApplication) getApplication()).getMusicPlayer();
        player.getIndex().observe(this, i -> updatePlayingRow());
        player.getState().observe(this, s -> updatePlayingRow());
        if (savedInstanceState != null) {
            ArrayList<String> keys = savedInstanceState.getStringArrayList(STATE_EXPANDED);
            if (keys != null) {
                expanded.addAll(keys);
            }
            loadedOnce = true;
        } else if (!hasImageAccess() || !hasMusicAccess()) {
            // ask once when the screen is opened. With some access, the list shows what can be read
            permissionLauncher.launch(PERMISSIONS);
        }
    }

    /** on resume. Read the media store again (files or permissions may have changed). */
    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    /**
     * save the expanded folders
     * @param outState state
     */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(STATE_EXPANDED, new ArrayList<>(expanded));
    }

    /** on destroy. Stop the reading thread. */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    /**
     * back button of the tool bar
     * @param item menu item
     * @return true if handled
     */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** @return true if some or all images can be read */
    private boolean hasImageAccess() {
        return MyApplication.getPhotoAccess(this) != MyApplication.PhotoAccess.NONE;
    }

    /** @return true if the music can be read */
    private boolean hasMusicAccess() {
        return checkSelfPermission(android.Manifest.permission.READ_MEDIA_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** result of the permission request */
    private void onPermissionResult() {
        if (!hasImageAccess() && !hasMusicAccess()) {
            MyApplication.showAccessDeniedDialog(this,
                    R.string.explorer_access_denied_title, R.string.explorer_access_denied);
        } else if (MyApplication.getPhotoAccess(this) == MyApplication.PhotoAccess.PARTIAL) {
            Toast.makeText(this, R.string.explorer_access_partial, Toast.LENGTH_LONG).show();
        }
        reload();
    }

    /** read the media store in the background, then show the tree */
    private void reload() {
        if (tree.isEmpty()) {
            binding.empty.setText(R.string.explorer_loading);
            binding.empty.setVisibility(View.VISIBLE);
        }
        final boolean images = hasImageAccess();
        final boolean music = hasMusicAccess();
        final String primaryLabel = getString(R.string.explorer_internal_storage);
        final String volumeFormat = getString(R.string.explorer_volume);
        final ContentResolver resolver = getContentResolver();
        try {
            executor.execute(() -> {
                MediaTree newTree = new MediaTree();
                if (images) {
                    query(resolver, newTree, MediaTree.Kind.IMAGE, primaryLabel, volumeFormat);
                }
                if (music) {
                    query(resolver, newTree, MediaTree.Kind.MUSIC, primaryLabel, volumeFormat);
                }
                newTree.sort();
                runOnUiThread(() -> show(newTree));
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            // the activity is being destroyed
        }
    }

    /**
     * read the images or the music from the media store (background thread)
     * @param resolver content resolver
     * @param tree tree to add the files to
     * @param kind images or music
     * @param primaryLabel name of the primary volume
     * @param volumeFormat name format of the other volumes
     */
    private void query(ContentResolver resolver, MediaTree tree, MediaTree.Kind kind,
                       String primaryLabel, String volumeFormat) {
        final boolean isImage = (kind == MediaTree.Kind.IMAGE);
        final Uri uri = isImage ? MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        final String[] projection = isImage
                ? new String[] {
                        MediaStore.MediaColumns._ID,
                        MediaStore.MediaColumns.DISPLAY_NAME,
                        MediaStore.MediaColumns.MIME_TYPE,
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        MediaStore.MediaColumns.VOLUME_NAME }
                : new String[] {
                        MediaStore.MediaColumns._ID,
                        MediaStore.MediaColumns.DISPLAY_NAME,
                        MediaStore.MediaColumns.MIME_TYPE,
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        MediaStore.MediaColumns.VOLUME_NAME,
                        MediaStore.MediaColumns.DURATION };
        // only music, not ringtones, alarms or voice recordings
        final String selection = isImage ? null : MediaStore.Audio.Media.IS_MUSIC + " != 0";
        try (Cursor cursor = resolver.query(uri, projection, selection, null, null)) {
            if (cursor == null) {
                return;
            }
            int idColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID);
            int nameColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME);
            int mimeColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE);
            int pathColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH);
            int volumeColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.VOLUME_NAME);
            int durationColumn = isImage ? -1 : cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION);
            while (cursor.moveToNext()) {
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
                long id = cursor.getLong(idColumn);
                String volume = cursor.getString(volumeColumn);
                if (volume == null) {
                    volume = MediaTree.VOLUME_PRIMARY;
                }
                String label = MediaTree.VOLUME_PRIMARY.equals(volume)
                        ? primaryLabel : String.format(Locale.ROOT, volumeFormat, volume);
                long duration = (durationColumn < 0) ? 0 : cursor.getLong(durationColumn);
                MediaTree.Item item = new MediaTree.Item(
                        ContentUris.withAppendedId(uri, id),
                        cursor.getString(nameColumn),
                        cursor.getString(mimeColumn),
                        kind, duration);
                tree.add(volume, label, cursor.getString(pathColumn), item);
            }
        } catch (RuntimeException e) {
            // for example a SecurityException when the permission was revoked meanwhile
            ((MyApplication) getApplication()).appendLog(e.getClass().getName() + "\n" + e.getMessage());
        }
    }

    /**
     * show the tree read by {@link #reload()}
     * @param newTree tree
     */
    private void show(MediaTree newTree) {
        if (isDestroyed()) {
            return;
        }
        tree = newTree;
        if (!loadedOnce && !tree.isEmpty()) {
            // open the volumes at first (not while the tree is empty, before the permission is granted)
            for (MediaTree.Folder root : tree.getRoots()) {
                expanded.add(root.key);
            }
            loadedOnce = true;
            revealPlayingMusic();
        }
        if (tree.isEmpty()) {
            binding.empty.setText((hasImageAccess() || hasMusicAccess())
                    ? R.string.explorer_empty : R.string.explorer_access_denied);
            binding.empty.setVisibility(View.VISIBLE);
        } else {
            binding.empty.setVisibility(View.GONE);
        }
        updateRows();
    }

    /**
     * when a music is selected (playing, paused, or stopped), open the folders down to the folder of the music,
     * and scroll to the music. Called when the screen is opened.
     */
    private void revealPlayingMusic() {
        Uri playing = ((MyApplication) getApplication()).getMusicPlayer().getSelectedUri();
        if (playing == null) {
            return;
        }
        MediaTree.Folder folder = tree.findMusicFolder(item -> playing.equals(item.uri));
        if (folder == null) {
            return;
        }
        expanded.addAll(MediaTree.getPathKeys(folder));
        List<MediaTree.Row> newRows = tree.getRows(expanded);
        for (int i = 0; i < newRows.size(); i++) {
            MediaTree.Row row = newRows.get(i);
            if ((row.item != null) && playing.equals(row.item.uri)) {
                // scrolled in updateRows()
                pendingScrollPosition = i;
                break;
            }
        }
    }

    /** the current music or the player state changed: update the highlighted rows */
    private void updatePlayingRow() {
        Uri old = highlightedUri;
        highlightedUri = ((MyApplication) getApplication()).getMusicPlayer().getSelectedUri();
        // the old row (no longer highlighted) and the new row (highlighted, or play / pause icon)
        for (int i = 0; i < rows.size(); i++) {
            MediaTree.Item item = rows.get(i).item;
            if ((item != null) && (item.uri != null)
                    && (item.uri.equals(old) || item.uri.equals(highlightedUri))) {
                adapter.notifyItemChanged(i);
            }
        }
    }

    /** rebuild the rows from the tree and the expanded folders */
    @SuppressLint("NotifyDataSetChanged")
    private void updateRows() {
        rows.clear();
        rows.addAll(tree.getRows(expanded));
        adapter.notifyDataSetChanged();
        if ((0 <= pendingScrollPosition) && (pendingScrollPosition < rows.size())
                && (binding.list.getLayoutManager() instanceof LinearLayoutManager linear)) {
            // applied at the next layout: the row about a third from the top of the list
            int height = binding.list.getHeight();
            if (height <= 0) {
                height = getResources().getDisplayMetrics().heightPixels;
            }
            linear.scrollToPositionWithOffset(pendingScrollPosition, height / 3);
        }
        pendingScrollPosition = -1;
    }

    /**
     * a row was clicked
     * @param row row
     */
    private void onRowClick(MediaTree.Row row) {
        if (row.item == null) {
            // open or close the folder
            if (!expanded.remove(row.folder.key)) {
                expanded.add(row.folder.key);
            }
            updateRows();
        } else if (row.item.kind == MediaTree.Kind.IMAGE) {
            openImage(row.item);
        } else {
            openMusic(row.folder, row.item);
        }
    }

    /**
     * show the image in the image activity.
     * If the image is in the image list of the image mode, swiping continues from it.
     * @param item image
     */
    private void openImage(MediaTree.Item item) {
        MyApplication a = (MyApplication) getApplication();
        int position = -1;
        List<UriEtc> list = a.getUriEtcList();
        for (int i = 0; i < list.size(); i++) {
            if (item.uri.equals(list.get(i).uri)) {
                position = i;
                break;
            }
        }
        a.setImagePosition(position);
        a.setDownloadFlag(false);
        a.appendLog("Explorer: " + item.name);
        // load() reads the image and starts the image activity
        a.load(this, item.uri, item.mime);
    }

    /**
     * play the music. The other music in the same folder is used for continuous play.
     * @param folder folder of the music
     * @param item music
     */
    private void openMusic(MediaTree.Folder folder, MediaTree.Item item) {
        ArrayList<Uri> uris = new ArrayList<>();
        ArrayList<String> titles = new ArrayList<>();
        int index = 0;
        for (MediaTree.Item music : folder.getMusic()) {
            if (music == item) {
                index = uris.size();
            }
            uris.add(music.uri);
            titles.add(music.name);
        }
        Intent intent = new Intent(this, MusicActivity.class)
                .putParcelableArrayListExtra(MusicActivity.EXTRA_URIS, uris)
                .putStringArrayListExtra(MusicActivity.EXTRA_TITLES, titles)
                .putExtra(MusicActivity.EXTRA_INDEX, index)
                .putExtra(MusicActivity.EXTRA_FOLDER, folder.name);
        startActivity(intent);
    }

    /** view holder of a row */
    private static class RowHolder extends RecyclerView.ViewHolder {
        /** icon */
        final ImageView icon;
        /** name */
        final TextView name;
        /** counts or play time */
        final TextView detail;

        /**
         * constructor
         * @param view row view
         */
        RowHolder(View view) {
            super(view);
            icon = view.findViewById(R.id.icon);
            name = view.findViewById(R.id.name);
            detail = view.findViewById(R.id.detail);
        }
    }

    /** adapter of the rows */
    private class RowAdapter extends RecyclerView.Adapter<RowHolder> {
        @NonNull
        @Override
        public RowHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new RowHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.row_explorer, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull RowHolder holder, int position) {
            MediaTree.Row row = rows.get(position);
            int indent = (int) (row.depth * 20 * getResources().getDisplayMetrics().density);
            holder.itemView.setPaddingRelative(indent, holder.itemView.getPaddingTop(),
                    holder.itemView.getPaddingEnd(), holder.itemView.getPaddingBottom());
            boolean current = (row.item != null) && (row.item.kind == MediaTree.Kind.MUSIC)
                    && (highlightedUri != null) && highlightedUri.equals(row.item.uri);
            holder.itemView.setActivated(current);
            holder.name.setTypeface(null, current ? Typeface.BOLD : Typeface.NORMAL);
            if (row.item == null) {
                MediaTree.Folder folder = row.folder;
                boolean open = expanded.contains(folder.key);
                holder.icon.setImageResource(open ? R.drawable.ic_folder_open : R.drawable.ic_folder);
                holder.name.setText(folder.name);
                holder.detail.setText(getString(R.string.explorer_folder_count,
                        folder.getImageCount(), folder.getMusicCount()));
                holder.itemView.setContentDescription(getString(open
                        ? R.string.explorer_close_folder : R.string.explorer_open_folder, folder.name));
            } else {
                MediaTree.Item item = row.item;
                boolean image = (item.kind == MediaTree.Kind.IMAGE);
                if (current) {
                    // play icon while playing, pause icon while paused, music icon when stopped
                    MusicPlayer player = ((MyApplication) getApplication()).getMusicPlayer();
                    MusicPlayer.State state = player.getState().getValue();
                    holder.icon.setImageResource(player.isPlaying() ? R.drawable.ic_play
                            : (state == MusicPlayer.State.STOPPED) ? R.drawable.ic_music
                            : R.drawable.ic_pause);
                } else {
                    holder.icon.setImageResource(image ? R.drawable.ic_image : R.drawable.ic_music);
                }
                holder.name.setText(item.name);
                holder.detail.setText(image ? "" : MusicPlayer.formatTime(item.durationMs));
                holder.itemView.setContentDescription(current
                        ? getString(R.string.explorer_playing, item.name) : null);
            }
            holder.itemView.setOnClickListener(v -> onRowClick(row));
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }
    }
}
