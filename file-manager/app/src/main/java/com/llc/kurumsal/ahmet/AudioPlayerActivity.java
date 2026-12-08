package com.llc.kurumsal.ahmet;

import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

public class AudioPlayerActivity extends AppCompatActivity {

    private MediaPlayer mediaPlayer;
    private SeekBar seekBar;
    private TextView timeText;
    private Button playPauseBtn;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                int current = mediaPlayer.getCurrentPosition();
                int duration = mediaPlayer.getDuration();
                if (duration > 0) {
                    seekBar.setMax(duration);
                    seekBar.setProgress(current);
                    timeText.setText(formatTime(current) + " / " + formatTime(duration));
                }
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String filePath = getIntent().getStringExtra("file_path");
        if (filePath == null) {
            finish();
            return;
        }
        File file = new File(filePath);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(24, 32, 24, 24);
        topBar.setBackgroundColor(Color.parseColor("#1E293B"));

        Button backBtn = new Button(this);
        backBtn.setText("Geri");
        backBtn.setOnClickListener(v -> finish());
        topBar.addView(backBtn);

        TextView titleView = new TextView(this);
        titleView.setText("Ahmet's Audio Sound Tree");
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(18);
        titleView.setPadding(24, 0, 0, 0);
        topBar.addView(titleView);

        root.addView(topBar);

        LinearLayout centerBox = new LinearLayout(this);
        centerBox.setOrientation(LinearLayout.VERTICAL);
        centerBox.setGravity(Gravity.CENTER);
        centerBox.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        centerBox.setPadding(32, 32, 32, 32);

        TextView iconText = new TextView(this);
        iconText.setText("Ses Oynatıcı");
        iconText.setTextColor(Color.parseColor("#38BDF8"));
        iconText.setTextSize(22);
        iconText.setGravity(Gravity.CENTER);
        centerBox.addView(iconText);

        TextView fileLabel = new TextView(this);
        fileLabel.setText(file.getName());
        fileLabel.setTextColor(Color.WHITE);
        fileLabel.setTextSize(16);
        fileLabel.setGravity(Gravity.CENTER);
        fileLabel.setPadding(16, 24, 16, 16);
        centerBox.addView(fileLabel);

        root.addView(centerBox);

        seekBar = new SeekBar(this);
        seekBar.setPadding(32, 24, 32, 8);
        root.addView(seekBar);

        timeText = new TextView(this);
        timeText.setText("00:00 / 00:00");
        timeText.setTextColor(Color.WHITE);
        timeText.setGravity(Gravity.CENTER);
        timeText.setPadding(16, 8, 16, 16);
        root.addView(timeText);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(24, 16, 24, 36);

        Button rewindBtn = new Button(this);
        rewindBtn.setText("<< 10 sn");
        rewindBtn.setOnClickListener(v -> {
            if (mediaPlayer != null) {
                int pos = Math.max(0, mediaPlayer.getCurrentPosition() - 10000);
                mediaPlayer.seekTo(pos);
                seekBar.setProgress(pos);
            }
        });
        controls.addView(rewindBtn);

        playPauseBtn = new Button(this);
        playPauseBtn.setText("Duraklat");
        playPauseBtn.setOnClickListener(v -> {
            if (mediaPlayer != null) {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.pause();
                    playPauseBtn.setText("Oynat");
                } else {
                    mediaPlayer.start();
                    playPauseBtn.setText("Duraklat");
                }
            }
        });
        controls.addView(playPauseBtn);

        Button forwardBtn = new Button(this);
        forwardBtn.setText("10 sn >>");
        forwardBtn.setOnClickListener(v -> {
            if (mediaPlayer != null) {
                int duration = mediaPlayer.getDuration();
                int pos = Math.min(duration, mediaPlayer.getCurrentPosition() + 10000);
                mediaPlayer.seekTo(pos);
                seekBar.setProgress(pos);
            }
        });
        controls.addView(forwardBtn);

        root.addView(controls);
        setContentView(root);

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser && mediaPlayer != null) {
                    mediaPlayer.seekTo(progress);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(this, Uri.fromFile(file));
            mediaPlayer.prepareAsync();
            mediaPlayer.setOnPreparedListener(mp -> {
                int duration = mediaPlayer.getDuration();
                seekBar.setMax(duration);
                timeText.setText("00:00 / " + formatTime(duration));
                mediaPlayer.start();
                playPauseBtn.setText("Duraklat");
                handler.post(updateRunnable);
            });
            mediaPlayer.setOnCompletionListener(mp -> playPauseBtn.setText("Oynat"));
        } catch (IOException e) {
            Toast.makeText(this, "Ses dosyası açılamadı: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private String formatTime(int ms) {
        int totalSeconds = ms / 1000;
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(updateRunnable);
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}
