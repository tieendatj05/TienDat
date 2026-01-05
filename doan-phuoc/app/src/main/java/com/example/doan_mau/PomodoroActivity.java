package com.example.doan_mau;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.card.MaterialCardView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PomodoroActivity extends AppCompatActivity {

    private enum Mode {
        POMODORO("#BA4949", "Time to focus!"),
        SHORT_BREAK("#38858A", "Time for a break!"),
        LONG_BREAK("#397097", "Time for a break!");

        final String color;
        final String desc;
        int hours = 0, minutes = 5, seconds = 0; // Default for breaks

        Mode(String color, String desc) {
            this.color = color;
            this.desc = desc;
            if (this.name().equals("POMODORO")) {
                this.minutes = 25;
            } else if (this.name().equals("LONG_BREAK")) {
                this.minutes = 15;
            }
        }

        long getTimeInMillis() {
            return (long) (hours * 3600 + minutes * 60 + seconds) * 1000;
        }
    }

    private static class FocusTask {
        String name;
        int hours, minutes, seconds;
        boolean isCompleted = false;

        FocusTask(String name, int hours, int minutes, int seconds) {
            this.name = name;
            this.hours = hours;
            this.minutes = minutes;
            this.seconds = seconds;
        }

        long getTimeInMillis() {
            return (long) (hours * 3600 + minutes * 60 + seconds) * 1000;
        }
    }

    private TextView tvTimer, tvTaskDescription;
    private TextView tabPomodoro, tabShortBreak, tabLongBreak;
    private Button btnStartStop, btnAddFocusTask;
    private ImageButton btnSettings;
    private LinearLayout mainLayout, taskListContainer;

    private CountDownTimer countDownTimer;
    private boolean timerRunning;
    private long timeLeftInMillis;
    private Mode currentMode = Mode.POMODORO;
    private final List<FocusTask> taskList = new ArrayList<>();
    private FocusTask selectedTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pomodoro);

        initViews();
        setupListeners();

        // Default task
        FocusTask defaultTask = new FocusTask("Đang học Lập trình Web", 0, 25, 0);
        taskList.add(defaultTask);
        selectedTask = defaultTask;

        refreshTaskList();
        switchMode(Mode.POMODORO);
    }

    private void initViews() {
        mainLayout = findViewById(R.id.mainLayout);
        tvTimer = findViewById(R.id.tvTimer);
        tvTaskDescription = findViewById(R.id.tvTaskDescription);
        btnStartStop = findViewById(R.id.btnStartStop);
        btnAddFocusTask = findViewById(R.id.btnAddFocusTask);
        btnSettings = findViewById(R.id.btnSettings);
        taskListContainer = findViewById(R.id.taskListContainer);

        tabPomodoro = findViewById(R.id.tabPomodoro);
        tabShortBreak = findViewById(R.id.tabShortBreak);
        tabLongBreak = findViewById(R.id.tabLongBreak);
    }

    private void setupListeners() {
        tabPomodoro.setOnClickListener(v -> switchMode(Mode.POMODORO));
        tabShortBreak.setOnClickListener(v -> switchMode(Mode.SHORT_BREAK));
        tabLongBreak.setOnClickListener(v -> switchMode(Mode.LONG_BREAK));

        btnStartStop.setOnClickListener(v -> {
            if (timerRunning) {
                pauseTimer();
            } else {
                startTimer();
            }
        });

        btnAddFocusTask.setOnClickListener(v -> showTaskEditDialog(null));
        btnSettings.setOnClickListener(v -> showSettingsDialog());
    }

    private void refreshTaskList() {
        taskListContainer.removeAllViews();
        for (FocusTask task : taskList) {
            addTaskView(task);
        }
    }

    private void addTaskView(FocusTask task) {
        View taskView = LayoutInflater.from(this).inflate(R.layout.item_pomodoro_task, taskListContainer, false);
        MaterialCardView card = taskView.findViewById(R.id.cardTask);
        CheckBox cb = taskView.findViewById(R.id.cbTask);
        TextView tvName = taskView.findViewById(R.id.tvTaskName);
        TextView tvTime = taskView.findViewById(R.id.tvTaskTimeDisplay);
        ImageButton btnEdit = taskView.findViewById(R.id.btnEditTask);

        tvName.setText(task.name);
        String timeStr = String.format(Locale.getDefault(), "%02d:%02d:%02d", task.hours, task.minutes, task.seconds);
        if (tvTime != null) tvTime.setText(timeStr);

        updateTaskItemUI(task, card, cb, tvName);

        cb.setOnCheckedChangeListener((buttonView, isChecked) -> {
            task.isCompleted = isChecked;
            updateTaskItemUI(task, card, cb, tvName);
        });

        card.setOnClickListener(v -> {
            if (currentMode == Mode.POMODORO) {
                selectedTask = task;
                timeLeftInMillis = task.getTimeInMillis();
                updateUI();
                refreshTaskList(); // Update selection highlights
            }
        });

        btnEdit.setOnClickListener(v -> showTaskEditDialog(task));

        taskListContainer.addView(taskView);
    }

    private void updateTaskItemUI(FocusTask task, MaterialCardView card, CheckBox cb, TextView tvName) {
        cb.setChecked(task.isCompleted);
        if (task.isCompleted) {
            tvName.setPaintFlags(tvName.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            tvName.setTextColor(Color.GRAY);
        } else {
            tvName.setPaintFlags(tvName.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            tvName.setTextColor(Color.parseColor("#333333"));
        }

        if (task == selectedTask && currentMode == Mode.POMODORO) {
            card.setCardBackgroundColor(Color.parseColor("#F5F5F5"));
            card.setStrokeColor(Color.parseColor(Mode.POMODORO.color));
            card.setStrokeWidth(4);
        } else {
            card.setCardBackgroundColor(Color.WHITE);
            card.setStrokeWidth(0);
        }
    }

    private void showTaskEditDialog(FocusTask task) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_task_edit, null);
        builder.setView(view);

        EditText etName = view.findViewById(R.id.etTaskName);
        EditText etHH = view.findViewById(R.id.etTaskHH);
        EditText etMM = view.findViewById(R.id.etTaskMM);
        EditText etSS = view.findViewById(R.id.etTaskSS);

        if (task != null) {
            etName.setText(task.name);
            etHH.setText(String.format(Locale.getDefault(), "%02d", task.hours));
            etMM.setText(String.format(Locale.getDefault(), "%02d", task.minutes));
            etSS.setText(String.format(Locale.getDefault(), "%02d", task.seconds));
        }

        setupAutoNext(etHH, etMM);
        setupAutoNext(etMM, etSS);

        builder.setPositiveButton("LƯU", (dialog, which) -> {
            String name = etName.getText().toString();
            int hh = parseOrDefault(etHH.getText().toString(), 0);
            int mm = parseOrDefault(etMM.getText().toString(), 0);
            int ss = parseOrDefault(etSS.getText().toString(), 0);

            if (task == null) {
                FocusTask newTask = new FocusTask(name, hh, mm, ss);
                taskList.add(newTask);
            } else {
                task.name = name;
                task.hours = hh;
                task.minutes = mm;
                task.seconds = ss;
                if (task == selectedTask && !timerRunning && currentMode == Mode.POMODORO) {
                    timeLeftInMillis = task.getTimeInMillis();
                    updateUI();
                }
            }
            refreshTaskList();
        });
        builder.setNegativeButton("HỦY", null);
        
        AlertDialog dialog = builder.create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor(currentMode.color));
    }

    private int parseOrDefault(String s, int def) {
        try { return Integer.parseInt(s); } catch (Exception e) { return def; }
    }

    private void showSettingsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_timer_settings, null);
        builder.setView(view);

        builder.setPositiveButton("SAVE", (dialog, which) -> {
            updateUI();
        });
        builder.show();
    }

    private void setupAutoNext(EditText current, EditText next) {
        current.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() == 2) next.requestFocus();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void switchMode(Mode mode) {
        if (timerRunning) pauseTimer();
        currentMode = mode;
        if (mode == Mode.POMODORO && selectedTask != null) {
            timeLeftInMillis = selectedTask.getTimeInMillis();
        } else {
            timeLeftInMillis = mode.getTimeInMillis();
        }
        updateUI();
        updateTabs();
        refreshTaskList();
    }

    private void updateUI() {
        mainLayout.setBackgroundColor(Color.parseColor(currentMode.color));
        String desc = currentMode.desc;
        if (currentMode == Mode.POMODORO && selectedTask != null) {
            desc = "Đang tập trung: " + selectedTask.name;
        }
        tvTaskDescription.setText(desc);
        btnStartStop.setTextColor(Color.parseColor(currentMode.color));
        updateCountDownText();
    }

    private void updateTabs() {
        tabPomodoro.setBackgroundResource(currentMode == Mode.POMODORO ? R.drawable.tab_selected_bg : 0);
        tabShortBreak.setBackgroundResource(currentMode == Mode.SHORT_BREAK ? R.drawable.tab_selected_bg : 0);
        tabLongBreak.setBackgroundResource(currentMode == Mode.LONG_BREAK ? R.drawable.tab_selected_bg : 0);
    }

    private void startTimer() {
        countDownTimer = new CountDownTimer(timeLeftInMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeftInMillis = millisUntilFinished;
                updateCountDownText();
            }
            @Override
            public void onFinish() {
                timerRunning = false;
                btnStartStop.setText("START");
                playAlarmSound();
            }
        }.start();
        timerRunning = true;
        btnStartStop.setText("STOP");
    }

    private void pauseTimer() {
        if (countDownTimer != null) countDownTimer.cancel();
        timerRunning = false;
        btnStartStop.setText("START");
    }

    private void updateCountDownText() {
        long totalSeconds = timeLeftInMillis / 1000;
        int hh = (int) (totalSeconds / 3600);
        int mm = (int) ((totalSeconds % 3600) / 60);
        int ss = (int) (totalSeconds % 60);
        tvTimer.setText(hh > 0 ? String.format(Locale.getDefault(), "%02d:%02d:%02d", hh, mm, ss) 
                             : String.format(Locale.getDefault(), "%02d:%02d", mm, ss));
    }

    private void playAlarmSound() {
        try {
            MediaPlayer mp = MediaPlayer.create(this, R.raw.rain_sound);
            if (mp != null) {
                mp.start();
                mp.setOnCompletionListener(MediaPlayer::release);
            }
        } catch (Exception e) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) countDownTimer.cancel();
    }
}
