package com.example.wenxin;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.MediaSession;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MusicPlayerActivity extends AppCompatActivity {
    private static final String TAG = "MusicPlayerActivity";

    public static final String ACTION_TOGGLE_PLAYBACK = "com.example.wenxin.action.TOGGLE_PLAYBACK";
    public static final String EXTRA_SONG_ID = "extra_song_id";
    private static final String CHANNEL_ID = "music_playback";
    private static final int NOTIFICATION_ID = 2401;
    private static final int REQUEST_NOTIFICATION_PERMISSION = 2402;
    private static WeakReference<MusicPlayerActivity> activeActivity;

    private final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Song currentSong;
    private List<Song> historySongs;
    private int currentIndex = -1;
    private ExoPlayer player;
    private MediaSession mediaSession;
    private LyricsView lyricsView;
    private SeekBar seekBar;
    private TextView tvCurrentTime, tvDuration, btnPlayPause, tvTitle, tvSubtitle, tvStatus;
    private ImageView ivCover;
    private View coverDisc;
    private android.animation.ObjectAnimator coverAnimator;
    private boolean userSeeking;

    private final Runnable progressUpdater = new Runnable() {
        @Override public void run() { updateProgress(); handler.postDelayed(this, 500L); }
    };

    public static void start(Context context, Song song) {
        if (song != null) {
            new NowPlayingSongStore(context).save(song);
        }
        Intent intent = new Intent(context, MusicPlayerActivity.class);
        if (song != null && song.getId() != null && !song.getId().trim().isEmpty()) {
            intent.putExtra(EXTRA_SONG_ID, song.getId());
        }
        Log.d(TAG, "start player, songId=" + (song == null ? "null" : song.getId()) + ", title=" + (song == null ? "null" : song.getTitle()));
        context.startActivity(intent);
    }

    public static void handlePlaybackAction(String action) {
        MusicPlayerActivity activity = activeActivity == null ? null : activeActivity.get();
        if (activity != null && ACTION_TOGGLE_PLAYBACK.equals(action)) {
            activity.togglePlayback();
            activity.showPlaybackNotification();
        }
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate entered");
        activeActivity = new WeakReference<>(this);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_music_player);
        createNotificationChannel();
        requestNotificationPermissionIfNeeded();
        currentSong = resolveSongFromIntent();
        if (currentSong == null) { Log.e(TAG, "onCreate abort: currentSong is null"); Toast.makeText(this, "未找到历史歌曲", Toast.LENGTH_SHORT).show(); finish(); return; }
        Log.d(TAG, "onCreate resolved song, id=" + currentSong.getId() + ", title=" + currentSong.getTitle());
        historySongs = java.util.Collections.singletonList(currentSong);
        currentIndex = 0;
        initViews();
        bindSong(currentSong);
        initPlayer();
    }

    private Song resolveSongFromIntent() {
        Song selectedSong = new NowPlayingSongStore(this).get();
        if (selectedSong != null) {
            Log.d(TAG, "resolveSongFromIntent: found song from now playing store, id=" + selectedSong.getId());
            return selectedSong;
        }
        String songId = getIntent().getStringExtra(EXTRA_SONG_ID);
        if (songId != null && !songId.trim().isEmpty()) {
            Log.d(TAG, "resolveSongFromIntent: trying history lookup, id=" + songId);
            Song song = new SongHistoryRepository(this).findById(songId);
            if (song != null) {
                Log.d(TAG, "resolveSongFromIntent: history lookup success, title=" + song.getTitle());
                return song;
            }
            Log.d(TAG, "resolveSongFromIntent: history lookup failed");
        }
        String json = getIntent().getStringExtra(Song.EXTRA_SONG_JSON);
        Log.d(TAG, "resolveSongFromIntent: falling back to json, hasJson=" + (json != null && !json.trim().isEmpty()));
        return Song.fromJson(json);
    }

    private void initViews() {
        findViewById(R.id.btnMusicPlayerBack).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.btnPrevSong)).setText("‹");
        ((TextView) findViewById(R.id.btnNextSong)).setText("›");
        findViewById(R.id.btnDownload).setOnClickListener(v -> downloadCurrentSong());
        findViewById(R.id.btnShare).setOnClickListener(v -> shareCurrentSong());
        findViewById(R.id.btnPrevSong).setOnClickListener(v -> playSibling(-1));
        findViewById(R.id.btnNextSong).setOnClickListener(v -> playSibling(1));
        tvTitle = findViewById(R.id.tvPlayerTitle);
        tvSubtitle = findViewById(R.id.tvPlayerSubtitle);
        tvStatus = findViewById(R.id.tvPlayerStatus);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvDuration = findViewById(R.id.tvDuration);
        btnPlayPause = findViewById(R.id.btnPlayerToggle);
        btnPlayPause.setText("▶");
        seekBar = findViewById(R.id.seekPlayer);
        lyricsView = findViewById(R.id.lyricsView);
        ivCover = findViewById(R.id.ivPlayerCover);
        coverDisc = findViewById(R.id.coverDisc);
        btnPlayPause.setOnClickListener(v -> togglePlayback());
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) { tvCurrentTime.setText(LyricsSynchronizer.formatTime(progress)); lyricsView.setCurrentPosition(progress); }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { userSeeking = true; }
            @Override public void onStopTrackingTouch(SeekBar bar) { userSeeking = false; if (player != null) player.seekTo(bar.getProgress()); }
        });
    }

    private void bindSong(Song song) {
        Log.d(TAG, "bindSong start, id=" + song.getId() + ", hasAudio=" + SongHistoryLogic.hasPlayableAudio(song));
        tvTitle.setText(song.getTitle());
        tvSubtitle.setText(song.getArtistOrStyle() + " · " + song.getDescription());
        tvStatus.setText("正在加载播放器骨架...");
        tvDuration.setText(LyricsSynchronizer.formatTime(song.getDuration() * 1000L));
        seekBar.setMax(Math.max(1, song.getDuration() * 1000));
        seekBar.setProgress(0);
        tvCurrentTime.setText("00:00");
        lyricsView.setLyrics(Collections.emptyList());
        ivCover.setImageDrawable(getDrawable(R.drawable.ic_music_note));
        ivCover.setContentDescription(song.getTitle());
        Drawable drawable = getDrawable(R.drawable.bg_player_cover);
        if (drawable != null) ivCover.setBackground(drawable);
        loadSongArtworkAndLyricsAsync(song);
    }

    private void initPlayer() {
        Log.d(TAG, "initPlayer start, hasAudio=" + SongHistoryLogic.hasPlayableAudio(currentSong) + ", url=" + (currentSong == null ? "null" : currentSong.getAudioUrl()));
        if (!SongHistoryLogic.hasPlayableAudio(currentSong)) { showError("当前歌曲没有可播放的音频链接"); return; }
        player = new ExoPlayer.Builder(this).build();
        mediaSession = new MediaSession.Builder(this, player).build();
        player.setMediaItem(MediaItem.fromUri(Uri.parse(currentSong.getAudioUrl())));
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                Log.d(TAG, "player state changed=" + state);
                if (state == Player.STATE_READY) { tvStatus.setText("已准备播放"); seekBar.setMax((int) Math.max(1L, player.getDuration())); tvDuration.setText(LyricsSynchronizer.formatTime(player.getDuration())); showPlaybackNotification(); }
                else if (state == Player.STATE_ENDED) { updatePlayState(false); player.seekTo(0); showPlaybackNotification(); }
                else if (state == Player.STATE_BUFFERING) tvStatus.setText("加载中...");
            }
            @Override public void onIsPlayingChanged(boolean isPlaying) { updatePlayState(isPlaying); showPlaybackNotification(); }
            @Override public void onPlayerError(androidx.media3.common.PlaybackException error) { Log.e(TAG, "player error", error); showError("播放失败，请检查网络或音频地址"); }
        });
        player.prepare();
        player.play();
        handler.post(progressUpdater);
    }

    private void togglePlayback() { if (player == null) return; if (player.isPlaying()) player.pause(); else player.play(); }
    private void updatePlayState(boolean playing) { btnPlayPause.setText(playing ? "Ⅱ" : "▶"); if (playing) startCoverRotation(); else stopCoverRotation(); }
    private void updateProgress() { if (player == null || userSeeking) return; long p = Math.max(0L, player.getCurrentPosition()); seekBar.setProgress((int) p); tvCurrentTime.setText(LyricsSynchronizer.formatTime(p)); lyricsView.setCurrentPosition(p); }

    private void startCoverRotation() {
        if (coverAnimator == null) { coverAnimator = android.animation.ObjectAnimator.ofFloat(coverDisc, View.ROTATION, 0f, 360f); coverAnimator.setDuration(12000L); coverAnimator.setRepeatCount(android.animation.ValueAnimator.INFINITE); coverAnimator.setInterpolator(new LinearInterpolator()); }
        if (!coverAnimator.isStarted()) coverAnimator.start(); else coverAnimator.resume();
    }

    private void stopCoverRotation() { if (coverAnimator != null) coverAnimator.pause(); }

    private void playSibling(int offset) {
        if (historySongs == null || historySongs.isEmpty() || currentIndex < 0) { Toast.makeText(this, "没有更多历史歌曲", Toast.LENGTH_SHORT).show(); return; }
        int nextIndex = currentIndex + offset;
        if (nextIndex < 0 || nextIndex >= historySongs.size()) { Toast.makeText(this, "没有更多历史歌曲", Toast.LENGTH_SHORT).show(); return; }
        currentSong = historySongs.get(nextIndex); currentIndex = nextIndex; releasePlayer(); bindSong(currentSong); initPlayer();
    }

    private void downloadCurrentSong() { openOrShare(false); }
    private void shareCurrentSong() { openOrShare(true); }

    private void openOrShare(boolean share) {
        if (!SongHistoryLogic.hasPlayableAudio(currentSong)) { Toast.makeText(this, share ? "没有可分享的音频链接" : "没有可下载的音频链接", Toast.LENGTH_SHORT).show(); return; }
        if (share) { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_SUBJECT, currentSong.getTitle()); i.putExtra(Intent.EXTRA_TEXT, currentSong.getTitle() + "\n" + currentSong.getAudioUrl()); startActivity(Intent.createChooser(i, "分享歌曲")); }
        else { Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(currentSong.getAudioUrl())); if (i.resolveActivity(getPackageManager()) != null) startActivity(i); else Toast.makeText(this, "当前设备无法打开下载链接", Toast.LENGTH_SHORT).show(); }
    }

    private void loadSongArtworkAndLyricsAsync(Song song) {
        Log.d(TAG, "schedule async artwork/lyrics load, songId=" + (song == null ? "null" : song.getId()));
        backgroundExecutor.execute(() -> {
            List<LyricLine> parsedLines = parseLyricsSafely(song);
            android.graphics.Bitmap coverBitmap = loadCoverBitmap(song == null ? null : song.getCoverUrl());
            runOnUiThread(() -> applyLoadedArtworkAndLyrics(song, parsedLines, coverBitmap));
        });
    }

    private List<LyricLine> parseLyricsSafely(Song song) {
        if (song == null) {
            Log.d(TAG, "parseLyricsSafely skipped: song null");
            return Collections.emptyList();
        }
        String playableLyrics = MusicGenerationLogic.cleanPlayableLyrics(song.getLyrics());
        String alignedLyrics = MusicGenerationLogic.cleanPlayableLyrics(song.getAlignedLyrics());
        Log.d(TAG, "parseLyricsSafely start, lyricsLength=" + (playableLyrics == null ? 0 : playableLyrics.length()) + ", alignedLength=" + (alignedLyrics == null ? 0 : alignedLyrics.length()));
        return LyricsSynchronizer.parseMerged(playableLyrics, alignedLyrics, song.getDuration() * 1000L);
    }

    private android.graphics.Bitmap loadCoverBitmap(String coverUrl) {
        if (coverUrl == null || coverUrl.trim().isEmpty()) {
            Log.d(TAG, "loadCoverBitmap skipped: empty url");
            return null;
        }
        Log.d(TAG, "loadCoverBitmap start: " + coverUrl);
        try {
            java.net.URL url = new java.net.URL(coverUrl.trim());
            java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.connect();
            java.io.InputStream inputStream = connection.getInputStream();
            android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(inputStream);
            inputStream.close();
            connection.disconnect();
            return bitmap;
        } catch (Exception ignored) {
            return null;
        }
    }

    private void applyLoadedArtworkAndLyrics(Song song, List<LyricLine> lines, android.graphics.Bitmap coverBitmap) {
        if (song == null || currentSong == null || !song.getId().equals(currentSong.getId())) {
            Log.d(TAG, "applyLoadedArtworkAndLyrics skipped: song changed or null");
            return;
        }
        Log.d(TAG, "applyLoadedArtworkAndLyrics apply, lines=" + (lines == null ? 0 : lines.size()) + ", hasCover=" + (coverBitmap != null));
        lyricsView.setLyrics(lines);
        if (coverBitmap != null) {
            ivCover.setImageBitmap(coverBitmap);
        }
        tvStatus.setText(SongHistoryLogic.hasPlayableAudio(song) ? "已准备播放" : "暂无可播放音频");
    }

    private void createNotificationChannel() { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) { NotificationManager m = getSystemService(NotificationManager.class); if (m != null) m.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "音乐播放", NotificationManager.IMPORTANCE_LOW)); } }
    private void requestNotificationPermissionIfNeeded() { if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATION_PERMISSION); }

    private void showPlaybackNotification() {
        if (currentSong == null || Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        Intent toggle = new Intent(this, MusicPlaybackReceiver.class).setAction(ACTION_TOGGLE_PLAYBACK);
        PendingIntent togglePi = PendingIntent.getBroadcast(this, 0, toggle, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent contentPi = PendingIntent.getActivity(this, 1, getIntent(), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        boolean playing = player != null && player.isPlaying();
        NotificationCompat.Builder b = new NotificationCompat.Builder(this, CHANNEL_ID).setSmallIcon(R.drawable.ic_music_note).setContentTitle(currentSong.getTitle()).setContentText(currentSong.getArtistOrStyle()).setContentIntent(contentPi).setOngoing(playing).setOnlyAlertOnce(true).setPriority(NotificationCompat.PRIORITY_LOW).addAction(R.drawable.ic_music_note, playing ? "暂停" : "播放", togglePi);
        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, b.build());
    }

    private void showError(String message) { tvStatus.setText(message); Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); updatePlayState(false); }

    @Override protected void onDestroy() {
        super.onDestroy(); handler.removeCallbacksAndMessages(null); releasePlayer(); backgroundExecutor.shutdownNow(); NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID); if (activeActivity != null && activeActivity.get() == this) activeActivity = null;
    }

    private void releasePlayer() {
        if (mediaSession != null) { mediaSession.release(); mediaSession = null; }
        if (player != null) { player.release(); player = null; }
        stopCoverRotation();
    }

    private int indexOfSong(String id) { if (id == null || historySongs == null) return -1; for (int i = 0; i < historySongs.size(); i++) if (id.equals(historySongs.get(i).getId())) return i; return -1; }
}
