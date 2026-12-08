package com.llc.kurumsal.ahmet;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.util.Locale;

public class VideoPlayerActivity extends AppCompatActivity {

    private VideoView videoView;
    private SeekBar seekBar;
    private TextView timeText;
    private Button playPauseBtn;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            if (videoView != null && videoView.isPlaying()) {
                int current = videoView.getCurrentPosition();
                int duration = videoView.getDuration();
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
        root.setBackgroundColor(Color.parseColor("#111827"));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(24, 32, 24, 24);
        topBar.setBackgroundColor(Color.parseColor("#1F2937"));

        Button backBtn = new Button(this);
        backBtn.setText("Geri");
        backBtn.setOnClickListener(v -> finish());
        topBar.addView(backBtn);

        TextView titleView = new TextView(this);
        titleView.setText("Ahmet's Song Player");
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(18);
        titleView.setPadding(24, 0, 0, 0);
        topBar.addView(titleView);

        root.addView(topBar);

        TextView fileLabel = new TextView(this);
        fileLabel.setText(file.getName());
        fileLabel.setTextColor(Color.parseColor("#D1D5DB"));
        fileLabel.setTextSize(14);
        fileLabel.setPadding(24, 16, 24, 16);
        root.addView(fileLabel);

        videoView = new VideoView(this);
        LinearLayout.LayoutParams videoParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        videoView.setLayoutParams(videoParams);
        root.addView(videoView);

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
            int pos = Math.max(0, videoView.getCurrentPosition() - 10000);
            videoView.seekTo(pos);
            seekBar.setProgress(pos);
        });
        controls.addView(rewindBtn);

        playPauseBtn = new Button(this);
        playPauseBtn.setText("Duraklat");
        playPauseBtn.setOnClickListener(v -> {
            if (videoView.isPlaying()) {
                videoView.pause();
                playPauseBtn.setText("Oynat");
            } else {
                videoView.start();
                playPauseBtn.setText("Duraklat");
            }
        });
        controls.addView(playPauseBtn);

        Button forwardBtn = new Button(this);
        forwardBtn.setText("10 sn >>");
        forwardBtn.setOnClickListener(v -> {
            int duration = videoView.getDuration();
            int pos = Math.min(duration, videoView.getCurrentPosition() + 10000);
            videoView.seekTo(pos);
            seekBar.setProgress(pos);
        });
        controls.addView(forwardBtn);

        root.addView(controls);
        setContentView(root);

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) {
                    videoView.seekTo(progress);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        videoView.setVideoURI(Uri.fromFile(file));
        videoView.setOnPreparedListener(mp -> {
            int duration = videoView.getDuration();
            seekBar.setMax(duration);
            timeText.setText("00:00 / " + formatTime(duration));
            videoView.start();
            playPauseBtn.setText("Duraklat");
            handler.post(updateRunnable);
        });
        videoView.setOnCompletionListener(mp -> playPauseBtn.setText("Oynat"));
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
        if (videoView != null) {
            videoView.stopPlayback();
        }
    }
}
