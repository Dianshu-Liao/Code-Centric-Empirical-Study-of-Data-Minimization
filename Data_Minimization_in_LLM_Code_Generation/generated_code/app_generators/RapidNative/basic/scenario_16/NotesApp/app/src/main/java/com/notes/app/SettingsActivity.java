package com.notes.app;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.notes.app.data.AppSettings;
import com.notes.app.data.NoteDao;
import com.notes.app.data.NoteDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsActivity extends AppCompatActivity {

    private AppSettings settings;
    private NoteDao dao;
    private ExecutorService executor;

    private static final int[] NOTE_COLORS = {
            0xFFFFF9E6, 0xFFFFE0E0, 0xFFE0F0FF,
            0xFFE0FFE0, 0xFFFFF0E0, 0xFFF0E0FF,
            0xFFE0FFFF, 0xFFFFE0F0
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Settings");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        settings = new AppSettings(this);
        dao = NoteDatabase.getInstance(this).noteDao();
        executor = Executors.newSingleThreadExecutor();

        setupSortOptions();
        setupColorPicker();
        setupDeleteAll();
        updateNoteCount();
    }

    private void setupSortOptions() {
        RadioGroup sortGroup = findViewById(R.id.sort_group);
        String currentSort = settings.getSortBy();

        if (AppSettings.SORT_UPDATED_AT.equals(currentSort)) {
            sortGroup.check(R.id.sort_updated);
        } else if (AppSettings.SORT_CREATED_AT.equals(currentSort)) {
            sortGroup.check(R.id.sort_created);
        } else {
            sortGroup.check(R.id.sort_title);
        }

        sortGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.sort_updated) {
                settings.setSortBy(AppSettings.SORT_UPDATED_AT);
            } else if (checkedId == R.id.sort_created) {
                settings.setSortBy(AppSettings.SORT_CREATED_AT);
            } else if (checkedId == R.id.sort_title) {
                settings.setSortBy(AppSettings.SORT_TITLE);
            }
        });

        RadioGroup orderGroup = findViewById(R.id.order_group);
        String currentOrder = settings.getSortOrder();

        if (AppSettings.ORDER_DESC.equals(currentOrder)) {
            orderGroup.check(R.id.order_desc);
        } else {
            orderGroup.check(R.id.order_asc);
        }

        orderGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.order_desc) {
                settings.setSortOrder(AppSettings.ORDER_DESC);
            } else {
                settings.setSortOrder(AppSettings.ORDER_ASC);
            }
        });
    }

    private void setupColorPicker() {
        LinearLayout palette = findViewById(R.id.default_color_palette);
        palette.removeAllViews();
        int currentColor = settings.getDefaultColor();

        for (int color : NOTE_COLORS) {
            View dot = new View(this);
            int size = (int) (48 * getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMargins(0, 0, (int) (12 * getResources().getDisplayMetrics().density), 0);
            dot.setLayoutParams(params);

            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(color);
            if (color == currentColor) {
                bg.setStroke(4, 0xFF333333);
            }
            dot.setBackground(bg);

            dot.setOnClickListener(v -> {
                settings.setDefaultColor(color);
                rebuildColorPicker(color);
            });

            palette.addView(dot);
        }
    }

    private void rebuildColorPicker(int selectedColor) {
        LinearLayout palette = findViewById(R.id.default_color_palette);
        for (int i = 0; i < palette.getChildCount(); i++) {
            View dot = palette.getChildAt(i);
            int color = NOTE_COLORS[i];
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(color);
            if (color == selectedColor) {
                bg.setStroke(4, 0xFF333333);
            }
            dot.setBackground(bg);
        }
    }

    private void setupDeleteAll() {
        findViewById(R.id.btn_delete_all).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Delete All Notes")
                        .setMessage("This cannot be undone. All notes will be permanently deleted.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete All", (dialog, which) -> {
                            executor.execute(() -> {
                                dao.deleteAll();
                                runOnUiThread(() -> {
                                    Toast.makeText(this, "All notes deleted", Toast.LENGTH_SHORT).show();
                                    updateNoteCount();
                                });
                            });
                        })
                        .show()
        );
    }

    private void updateNoteCount() {
        executor.execute(() -> {
            int count = dao.getCount();
            runOnUiThread(() -> {
                TextView countText = findViewById(R.id.note_count_text);
                countText.setText(count + " note" + (count != 1 ? "s" : ""));
            });
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNoteCount();
    }
}
