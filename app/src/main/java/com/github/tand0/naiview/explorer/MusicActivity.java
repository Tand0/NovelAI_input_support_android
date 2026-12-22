package com.github.tand0.naiview.explorer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import com.github.tand0.naiview.MyApplication;

import com.github.tand0.naiview.R;
import com.github.tand0.naiview.databinding.ActivityMusicBinding;

import java.util.ArrayList;

/**
 * Plays the music of a folder: seek bar, play / pause, stop, previous and next.
 * Continuous play and random play are set in the settings.
 * The music is played by {@link MusicPlayer} of the application, so it goes on after this
 * screen is closed, until it is stopped or the app is removed from the recent apps.
 * Opened without music (from the notification), the screen shows the current music.
 */
public class MusicActivity extends AppCompatActivity {
    /** extra: uris of the music in the folder (ArrayList of Uri) */
    public static final String EXTRA_URIS = "uris";
    /** extra: names of the music (ArrayList of String) */
    public static final String EXTRA_TITLES = "titles";
    /** extra: index of the music to play first */
    public static final String EXTRA_INDEX = "index";
    /** extra: folder name */
    public static final String EXTRA_FOLDER = "folder";

    /** interval to update the seek bar */
    private static final long UPDATE_INTERVAL_MS = 250;

    /** binding */
    private ActivityMusicBinding binding;
    /** player */
    private MusicPlayer viewModel;
    /** handler to update the seek bar */
    private final Handler handler = new Handler(Looper.getMainLooper());
    /** true while the user moves the seek bar */
    private boolean seeking = false;
    /** updates the seek bar periodically */
    private final Runnable updater = new Runnable() {
        @Override
        public void run() {
            updatePosition();
            handler.postDelayed(this, UPDATE_INTERVAL_MS);
        }
    };

    /**
     * on create
     * @param savedInstanceState saved state
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMusicBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
        Intent intent = getIntent();
        viewModel = ((MyApplication) getApplication()).getMusicPlayer();
        ArrayList<Uri> uris = intent.getParcelableArrayListExtra(EXTRA_URIS, Uri.class);
        ArrayList<String> titles = intent.getStringArrayListExtra(EXTRA_TITLES);
        // new music from the explorer (not when the screen is recreated, for example rotated)
        if ((savedInstanceState == null) && (uris != null) && !uris.isEmpty()) {
            viewModel.setMusic(uris, titles, intent.getStringExtra(EXTRA_FOLDER));
            viewModel.play(intent.getIntExtra(EXTRA_INDEX, 0));
        }
        binding.folder.setText(viewModel.getFolder());
        //
        binding.buttonPlay.setOnClickListener(v -> viewModel.togglePlay());
        binding.buttonStop.setOnClickListener(v -> viewModel.stop());
        binding.buttonPrevious.setOnClickListener(v -> viewModel.previous());
        binding.buttonNext.setOnClickListener(v -> viewModel.next());
        binding.seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    binding.position.setText(MusicPlayer.formatTime(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                seeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                seeking = false;
                viewModel.seekTo(seekBar.getProgress());
            }
        });
        viewModel.getIndex().observe(this, i -> updateTitle());
        viewModel.getState().observe(this, this::updateState);
    }

    /** on resume: start updating the seek bar */
    @Override
    protected void onResume() {
        super.onResume();
        handler.post(updater);
    }

    /** on pause: stop updating the seek bar (the music goes on) */
    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(updater);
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

    /** show the name and the number of the current music */
    private void updateTitle() {
        Integer i = viewModel.getIndex().getValue();
        int index = (i == null) ? -1 : i;
        binding.title.setText(viewModel.getTitle(index));
        binding.number.setText(getString(R.string.music_number,
                Math.max(0, index) + 1, viewModel.getCount()));
        boolean many = viewModel.getCount() > 1;
        binding.buttonPrevious.setEnabled(many);
        binding.buttonNext.setEnabled(many);
    }

    /**
     * show the player state
     * @param state state
     */
    private void updateState(MusicPlayer.State state) {
        boolean playing = (state == MusicPlayer.State.PLAYING);
        binding.buttonPlay.setText(playing ? R.string.music_pause : R.string.music_play);
        binding.buttonPlay.setIconResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        binding.buttonStop.setEnabled(state != MusicPlayer.State.STOPPED);
        updatePosition();
    }

    /** show the position of the music */
    private void updatePosition() {
        int duration = viewModel.getDuration();
        binding.seekBar.setEnabled(duration > 0);
        binding.seekBar.setMax(Math.max(duration, 1));
        binding.duration.setText(MusicPlayer.formatTime(duration));
        if (!seeking) {
            int position = viewModel.getPosition();
            binding.seekBar.setProgress(position);
            binding.position.setText(MusicPlayer.formatTime(position));
        }
    }
}
