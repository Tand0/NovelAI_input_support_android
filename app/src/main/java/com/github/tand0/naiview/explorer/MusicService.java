package com.github.tand0.naiview.explorer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.IBinder;

import androidx.lifecycle.Observer;

import com.github.tand0.naiview.MyApplication;
import com.github.tand0.naiview.R;

/**
 * Foreground service that keeps the music of {@link MusicPlayer} playing in the background.
 * Shows a media notification (play / pause, previous, next, stop, seek bar) and a media session,
 * so the music can also be controlled from the lock screen and the headset.
 * Runs while a music is playing or paused; stops when the music is stopped,
 * or when the app is removed from the recent apps (android:stopWithTask in the manifest).
 */
public class MusicService extends Service {
    /** notification channel */
    private static final String CHANNEL_ID = "music";
    /** notification id */
    private static final int NOTIFICATION_ID = 1;
    /** action: play or pause */
    static final String ACTION_TOGGLE = "com.github.tand0.naiview.music.TOGGLE";
    /** action: stop */
    static final String ACTION_STOP = "com.github.tand0.naiview.music.STOP";
    /** action: next music */
    static final String ACTION_NEXT = "com.github.tand0.naiview.music.NEXT";
    /** action: previous music */
    static final String ACTION_PREVIOUS = "com.github.tand0.naiview.music.PREVIOUS";

    /** player */
    private MusicPlayer player;
    /** media session */
    private MediaSession session;
    /** observer of the player state */
    private final Observer<MusicPlayer.State> stateObserver = s -> update();
    /** observer of the current music */
    private final Observer<Integer> indexObserver = i -> update();
    /** pause when the headphones are unplugged */
    private final BroadcastReceiver noisyReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(intent.getAction())) {
                player.pause();
            }
        }
    };

    /** on create: session, notification channel, observers */
    @Override
    public void onCreate() {
        super.onCreate();
        player = ((MyApplication) getApplication()).getMusicPlayer();
        player.setServiceRunning(true);
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                getString(R.string.music_channel), NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.music_channel_description));
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        //
        session = new MediaSession(this, "NAIView music");
        session.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
                if (!player.isPlaying()) {
                    player.togglePlay();
                }
            }

            @Override
            public void onPause() {
                player.pause();
            }

            @Override
            public void onStop() {
                player.stop();
            }

            @Override
            public void onSkipToNext() {
                player.next();
            }

            @Override
            public void onSkipToPrevious() {
                player.previous();
            }

            @Override
            public void onSeekTo(long pos) {
                player.seekTo((int) pos);
                update();
            }
        });
        session.setSessionActivity(openActivityIntent());
        session.setActive(true);
        //
        registerReceiver(noisyReceiver, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                Context.RECEIVER_NOT_EXPORTED);
        player.getState().observeForever(stateObserver);
        player.getIndex().observeForever(indexObserver);
    }

    /**
     * start, or an action of the notification
     * @param intent intent (the action), may be null
     * @param flags flags
     * @param startId start id
     * @return not sticky: the music is not restarted after the process was killed
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // must be called soon after startForegroundService()
        startForeground(NOTIFICATION_ID, buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        String action = (intent == null) ? null : intent.getAction();
        if (ACTION_TOGGLE.equals(action)) {
            player.togglePlay();
        } else if (ACTION_STOP.equals(action)) {
            player.stop();
        } else if (ACTION_NEXT.equals(action)) {
            player.next();
        } else if (ACTION_PREVIOUS.equals(action)) {
            player.previous();
        }
        update();
        return START_NOT_STICKY;
    }

    /**
     * the app was removed from the recent apps: the app ends, so the music stops
     * @param rootIntent intent of the removed task
     */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        player.stop();
        super.onTaskRemoved(rootIntent);
    }

    /** on destroy: stop the music and release the session */
    @Override
    public void onDestroy() {
        player.getState().removeObserver(stateObserver);
        player.getIndex().removeObserver(indexObserver);
        player.setServiceRunning(false);
        player.stop();
        unregisterReceiver(noisyReceiver);
        session.setActive(false);
        session.release();
        super.onDestroy();
    }

    /**
     * not bound
     * @param intent intent
     * @return null
     */
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /** show the player state in the session and the notification; stop when the music stopped */
    private void update() {
        MusicPlayer.State state = player.getState().getValue();
        if ((state == null) || (state == MusicPlayer.State.STOPPED)) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return;
        }
        int sessionState = switch (state) {
            case PLAYING -> PlaybackState.STATE_PLAYING;
            case PAUSED -> PlaybackState.STATE_PAUSED;
            default -> PlaybackState.STATE_BUFFERING;
        };
        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                        | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_STOP
                        | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                        | PlaybackState.ACTION_SEEK_TO)
                .setState(sessionState, player.getPosition(),
                        (state == MusicPlayer.State.PLAYING) ? 1.0f : 0.0f)
                .build());
        session.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, player.getCurrentTitle())
                .putString(MediaMetadata.METADATA_KEY_ALBUM, player.getFolder())
                .putLong(MediaMetadata.METADATA_KEY_DURATION, player.getDuration())
                .build());
        // update the notification of the foreground service (a media notification needs no
        // notification permission)
        startForeground(NOTIFICATION_ID, buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
    }

    /** @return the media notification */
    private Notification buildNotification() {
        boolean playing = player.isPlaying();
        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_music)
                .setContentTitle(player.getCurrentTitle())
                .setContentText(player.getFolder())
                .setContentIntent(openActivityIntent())
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .addAction(action(R.drawable.ic_skip_previous, R.string.music_previous, ACTION_PREVIOUS, 1))
                .addAction(playing
                        ? action(R.drawable.ic_pause, R.string.music_pause, ACTION_TOGGLE, 2)
                        : action(R.drawable.ic_play, R.string.music_play, ACTION_TOGGLE, 2))
                .addAction(action(R.drawable.ic_skip_next, R.string.music_next, ACTION_NEXT, 3))
                .addAction(action(R.drawable.ic_stop, R.string.music_stop, ACTION_STOP, 4))
                .setStyle(new Notification.MediaStyle()
                        .setMediaSession(session.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2))
                .build();
    }

    /**
     * a button of the notification
     * @param icon icon
     * @param title title
     * @param action action sent to this service
     * @param requestCode request code (unique per action)
     * @return action
     */
    private Notification.Action action(int icon, int title, String action, int requestCode) {
        PendingIntent intent = PendingIntent.getService(this, requestCode,
                new Intent(this, MusicService.class).setAction(action),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Action.Builder(Icon.createWithResource(this, icon),
                getString(title), intent).build();
    }

    /** @return intent to open the music screen (without new music, it shows the current one) */
    private PendingIntent openActivityIntent() {
        Intent intent = new Intent(this, MusicActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
