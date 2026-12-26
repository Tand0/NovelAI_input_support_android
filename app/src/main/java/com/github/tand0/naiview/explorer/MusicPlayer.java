package com.github.tand0.naiview.explorer;

import android.app.Application;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.preference.PreferenceManager;

import com.github.tand0.naiview.MyApplication;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Music player of the application (one per process, owned by {@link MyApplication}).
 * The music goes on after {@link MusicActivity} is closed: while a music is playing or paused,
 * {@link MusicService} runs as a foreground service, so that the process is not frozen
 * in the background. The music stops with the stop button, or when the app is removed from
 * the recent apps.
 * Must be used on the main thread.
 */
public class MusicPlayer {

    /** player state */
    public enum State {
        /** stopped (no player) */
        STOPPED,
        /** preparing the music */
        PREPARING,
        /** playing */
        PLAYING,
        /** paused */
        PAUSED
    }

    /** application */
    private final Application application;
    /** music in the folder */
    private final List<Uri> uris = new ArrayList<>();
    /** names of the music */
    private final List<String> titles = new ArrayList<>();
    /** folder name */
    private String folder = "";
    /** index of the current music */
    private final MutableLiveData<Integer> index = new MutableLiveData<>(-1);
    /** player state */
    private final MutableLiveData<State> state = new MutableLiveData<>(State.STOPPED);
    /** player, null when stopped */
    private MediaPlayer player = null;
    /**
     * true when the music was stopped (stop button, or played to the end without a next music).
     * The music stays selected in the explorer mode until another music is played,
     * or the music stops by an error.
     */
    private boolean keepSelection = false;
    /** true while {@link MusicService} runs */
    private boolean serviceRunning = false;
    /** random generator for the random play */
    private final Random random = new Random();
    /** main thread */
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    /** audio manager, for the audio focus */
    private final AudioManager audioManager;
    /** audio focus request */
    private final AudioFocusRequest focusRequest;
    /** audio attributes of music */
    private final AudioAttributes attributes = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build();

    /**
     * constructor
     * @param application application
     */
    public MusicPlayer(Application application) {
        this.application = application;
        audioManager = application.getSystemService(AudioManager.class);
        focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener(this::onAudioFocusChange, mainHandler)
                .build();
    }

    /**
     * set the music of a folder. The current music is stopped.
     * @param newUris music
     * @param newTitles names of the music
     * @param newFolder folder name
     */
    public void setMusic(List<Uri> newUris, List<String> newTitles, String newFolder) {
        stop();
        uris.clear();
        titles.clear();
        uris.addAll(newUris);
        for (int i = 0; i < newUris.size(); i++) {
            titles.add((newTitles != null) && (i < newTitles.size()) ? newTitles.get(i) : "");
        }
        folder = (newFolder == null) ? "" : newFolder;
        index.setValue(-1);
    }

    /** @return index of the current music (-1 if none) */
    public LiveData<Integer> getIndex() {
        return index;
    }

    /** @return player state */
    public LiveData<State> getState() {
        return state;
    }

    /** @return folder name */
    public String getFolder() {
        return folder;
    }

    /** @return number of music in the folder */
    public int getCount() {
        return uris.size();
    }

    /**
     * name of a music
     * @param i index
     * @return name, "" if out of range
     */
    public String getTitle(int i) {
        return ((0 <= i) && (i < titles.size())) ? titles.get(i) : "";
    }

    /** @return uri of the current music, null if stopped */
    public Uri getCurrentUri() {
        Integer i = index.getValue();
        if ((state.getValue() == State.STOPPED) || (i == null) || (i < 0) || (uris.size() <= i)) {
            return null;
        }
        return uris.get(i);
    }

    /**
     * the music selected in the explorer mode: the current music while playing or paused,
     * and also after it was stopped (but not after an error)
     * @return uri of the selected music, null if none
     */
    public Uri getSelectedUri() {
        Integer i = index.getValue();
        if ((i == null) || (i < 0) || (uris.size() <= i)) {
            return null;
        }
        return ((state.getValue() != State.STOPPED) || keepSelection) ? uris.get(i) : null;
    }

    /** @return name of the current music */
    public String getCurrentTitle() {
        Integer i = index.getValue();
        return getTitle((i == null) ? -1 : i);
    }

    /** @return true if a music is playing */
    public boolean isPlaying() {
        return state.getValue() == State.PLAYING;
    }

    /** @return current position in milliseconds (0 when stopped) */
    public int getPosition() {
        State s = state.getValue();
        if ((player == null) || ((s != State.PLAYING) && (s != State.PAUSED))) {
            return 0;
        }
        return player.getCurrentPosition();
    }

    /** @return length of the current music in milliseconds (0 if unknown) */
    public int getDuration() {
        State s = state.getValue();
        if ((player == null) || ((s != State.PLAYING) && (s != State.PAUSED))) {
            return 0;
        }
        return Math.max(0, player.getDuration());
    }

    /**
     * play a music from the beginning
     * @param i index of the music
     */
    public void play(int i) {
        if ((i < 0) || (uris.size() <= i)) {
            return;
        }
        releasePlayer();
        keepSelection = false;
        index.setValue(i);
        MediaPlayer mp = new MediaPlayer();
        player = mp;
        mp.setAudioAttributes(attributes);
        // keep the CPU running while the screen is off
        mp.setWakeMode(application, android.os.PowerManager.PARTIAL_WAKE_LOCK);
        mp.setOnPreparedListener(p -> {
            if (p != player) {
                return;
            }
            if (requestFocus()) {
                p.start();
                setState(State.PLAYING);
            } else {
                setState(State.PAUSED);
            }
        });
        mp.setOnCompletionListener(p -> {
            if (p == player) {
                onCompletion();
            }
        });
        mp.setOnErrorListener((p, what, extra) -> {
            log("Music error: " + getTitle(i) + " (" + what + ", " + extra + ")");
            if (p == player) {
                stopOnError();
            }
            return true;
        });
        try {
            mp.setDataSource(application, uris.get(i));
            setState(State.PREPARING);
            mp.prepareAsync();
            log("Music: " + getTitle(i));
        } catch (IOException | RuntimeException e) {
            log("Music error: " + getTitle(i) + "\n" + e.getMessage());
            stopOnError();
        }
    }

    /** play or pause. When stopped, the current music is played from the beginning. */
    public void togglePlay() {
        State s = state.getValue();
        if (s == State.PLAYING) {
            pause();
        } else if ((s == State.PAUSED) && (player != null)) {
            if (requestFocus()) {
                player.start();
                setState(State.PLAYING);
            }
        } else if (s == State.STOPPED) {
            Integer i = index.getValue();
            play(((i == null) || (i < 0)) ? 0 : i);
        }
    }

    /** pause (does nothing if not playing) */
    public void pause() {
        if ((player != null) && (state.getValue() == State.PLAYING)) {
            player.pause();
            setState(State.PAUSED);
        }
    }

    /**
     * stop. The position goes back to the beginning.
     * The music stays selected in the explorer mode.
     */
    public void stop() {
        releasePlayer();
        keepSelection = true;
        setState(State.STOPPED);
    }

    /** stop by an error. The music is no longer selected in the explorer mode. */
    private void stopOnError() {
        releasePlayer();
        keepSelection = false;
        setState(State.STOPPED);
    }

    /** play the previous music of the folder (the last one before the first) */
    public void previous() {
        if (uris.isEmpty()) {
            return;
        }
        Integer i = index.getValue();
        int current = (i == null) ? 0 : i;
        play((current - 1 + uris.size()) % uris.size());
    }

    /** play the next music of the folder (random in the random mode) */
    public void next() {
        if (uris.isEmpty()) {
            return;
        }
        Integer i = index.getValue();
        int current = (i == null) ? -1 : i;
        play(isRandom() ? randomIndex(current) : (current + 1) % uris.size());
    }

    /**
     * move to a position
     * @param ms position in milliseconds
     */
    public void seekTo(int ms) {
        State s = state.getValue();
        if ((player != null) && ((s == State.PLAYING) || (s == State.PAUSED))) {
            player.seekTo(ms);
        }
    }

    /**
     * {@link MusicService} started or stopped
     * @param running true if running
     */
    void setServiceRunning(boolean running) {
        serviceRunning = running;
    }

    /**
     * change the state. While a music is playing or paused, the foreground service runs.
     * @param newState state
     */
    private void setState(State newState) {
        state.setValue(newState);
        if ((newState != State.STOPPED) && !serviceRunning) {
            try {
                application.startForegroundService(new Intent(application, MusicService.class));
                serviceRunning = true;
            } catch (RuntimeException e) {
                // for example ForegroundServiceStartNotAllowedException in the background
                log("Music service error: " + e.getMessage());
            }
        }
    }

    /**
     * the music ended. With continuous play, the next music of the folder is played:
     * in random order, or in order (after the last music, the first music again).
     * With only one music in the folder, the music is played again.
     */
    private void onCompletion() {
        Integer i = index.getValue();
        int current = (i == null) ? 0 : i;
        int next = getNextIndex(current, uris.size(), isContinuous(), isRandom(), random);
        if (next < 0) {
            stop();
        } else {
            play(next);
        }
    }

    /**
     * the music to play after a music ended
     * @param current index of the ended music
     * @param count number of music in the folder
     * @param continuous true for continuous play
     * @param randomOrder true for random play
     * @param random random generator
     * @return index of the next music, or -1 to stop
     */
    static int getNextIndex(int current, int count, boolean continuous, boolean randomOrder, Random random) {
        if (!continuous || (count <= 0)) {
            return -1;
        }
        if (count == 1) {
            // only one music: play it again
            return 0;
        }
        if (randomOrder) {
            // a different music, chosen at random
            int next = random.nextInt(count - 1);
            return (next >= current) ? next + 1 : next;
        }
        // in order; after the last music, back to the first music
        return (current + 1) % count;
    }

    /**
     * a random music other than the current one
     * @param current index of the current music
     * @return index
     */
    private int randomIndex(int current) {
        int next = getNextIndex(current, uris.size(), true, true, random);
        return (next < 0) ? Math.max(0, current) : next;
    }

    /** @return true if continuous play is set */
    private boolean isContinuous() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(application);
        return ((MyApplication) application).getMusicContinuous(preferences);
    }

    /** @return true if random play is set */
    private boolean isRandom() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(application);
        return ((MyApplication) application).getMusicRandom(preferences);
    }

    /** @return true if the audio focus was granted */
    private boolean requestFocus() {
        return audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    /**
     * another app took the audio focus (a call, another player): pause
     * @param focusChange focus change
     */
    private void onAudioFocusChange(int focusChange) {
        if ((focusChange == AudioManager.AUDIOFOCUS_LOSS)
                || (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)) {
            pause();
        }
    }

    /** release the player and the audio focus */
    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
        audioManager.abandonAudioFocusRequest(focusRequest);
    }

    /**
     * append to the log of the application
     * @param text text
     */
    private void log(String text) {
        ((MyApplication) application).appendLog(text);
    }

    /**
     * format a time
     * @param ms milliseconds
     * @return "m:ss", or "h:mm:ss" for an hour or more
     */
    public static String formatTime(long ms) {
        long seconds = Math.max(0, ms) / 1000;
        long h = seconds / 3600;
        long m = (seconds / 60) % 60;
        long s = seconds % 60;
        return (h > 0) ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
                : String.format(Locale.ROOT, "%d:%02d", m, s);
    }
}
