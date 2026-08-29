package com.example;

import android.Manifest;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements EventAdapter.OnEventClickListener {

    private CalendarProviderHelper calendarHelper;
    private EventAdapter adapter;
    private List<CalendarEvent> allEvents = new ArrayList<>();
    private List<CalendarEvent> filteredEvents = new ArrayList<>();

    private TextView tvTotalCount;
    private TextView tvRemindersCount;
    private TextView tvTodayCount;
    private TextView tvEmptyView;
    private RecyclerView recyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ChipGroup chipGroupFilter;

    private boolean hasCalendarPermission = false;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    new ActivityResultCallback<java.util.Map<String, Boolean>>() {
                        @Override
                        public void onActivityResult(java.util.Map<String, Boolean> result) {
                            Boolean calendarGranted = result.get(Manifest.permission.READ_CALENDAR);
                            hasCalendarPermission = calendarGranted != null && calendarGranted;
                            loadCalendarData();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        calendarHelper = new CalendarProviderHelper(this);
        ReminderNotificationHelper.createNotificationChannel(this);

        initViews();
        checkAndRequestPermissions();
    }

    private void initViews() {
        tvTotalCount = findViewById(R.id.tvTotalCount);
        tvRemindersCount = findViewById(R.id.tvRemindersCount);
        tvTodayCount = findViewById(R.id.tvTodayCount);
        tvEmptyView = findViewById(R.id.tvEmptyView);

        recyclerView = findViewById(R.id.recyclerViewEvents);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new EventAdapter(filteredEvents, this);
        recyclerView.setAdapter(adapter);

        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        swipeRefreshLayout.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                loadCalendarData();
            }
        });

        chipGroupFilter = findViewById(R.id.chipGroupFilter);
        chipGroupFilter.setOnCheckedChangeListener(new ChipGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(@NonNull ChipGroup group, int checkedId) {
                applyFilter();
            }
        });

        Button btnImportICS = findViewById(R.id.btnImportICS);
        btnImportICS.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showImportICSDialog();
            }
        });

        Button btnAddEvent = findViewById(R.id.btnAddEvent);
        btnAddEvent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddEventDialog();
            }
        });
    }

    private void checkAndRequestPermissions() {
        List<String> permissionsToRequest = new ArrayList<>();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.READ_CALENDAR);
        } else {
            hasCalendarPermission = true;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.WRITE_CALENDAR);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }

        if (!permissionsToRequest.isEmpty()) {
            permissionLauncher.launch(permissionsToRequest.toArray(new String[0]));
        } else {
            loadCalendarData();
        }
    }

    private void loadCalendarData() {
        swipeRefreshLayout.setRefreshing(true);
        allEvents = calendarHelper.fetchAllEvents(hasCalendarPermission);
        updateSummaryStats();
        applyFilter();
        swipeRefreshLayout.setRefreshing(false);
    }

    private void updateSummaryStats() {
        int total = allEvents.size();
        int upcomingReminders = 0;
        int todayEvents = 0;

        for (CalendarEvent e : allEvents) {
            if (e.isReminder() && e.isUpcoming()) {
                upcomingReminders++;
            }
            if (e.isToday()) {
                todayEvents++;
            }
        }

        tvTotalCount.setText(String.valueOf(total));
        tvRemindersCount.setText(String.valueOf(upcomingReminders));
        tvTodayCount.setText(String.valueOf(todayEvents));
    }

    private void applyFilter() {
        int checkedChipId = chipGroupFilter.getCheckedChipId();
        filteredEvents.clear();

        if (checkedChipId == R.id.chipReminders) {
            for (CalendarEvent e : allEvents) {
                if (e.isReminder() && e.isUpcoming()) {
                    filteredEvents.add(e);
                }
            }
        } else if (checkedChipId == R.id.chipToday) {
            for (CalendarEvent e : allEvents) {
                if (e.isToday()) {
                    filteredEvents.add(e);
                }
            }
        } else if (checkedChipId == R.id.chipImported) {
            for (CalendarEvent e : allEvents) {
                if ("Imported ICS".equalsIgnoreCase(e.getCalendarName())) {
                    filteredEvents.add(e);
                }
            }
        } else {
            // Default: All Events
            filteredEvents.addAll(allEvents);
        }

        adapter.updateData(filteredEvents);

        if (filteredEvents.isEmpty()) {
            tvEmptyView.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void showImportICSDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_import_ics, null);
        builder.setView(view);

        final EditText etIcsContent = view.findViewById(R.id.etIcsContent);
        Button btnLoadSample = view.findViewById(R.id.btnLoadSampleICS);

        final String sampleICS = "BEGIN:VCALENDAR\n" +
                "VERSION:2.0\n" +
                "PRODID:-//Google AI Studio//Calendar Reminders//EN\n" +
                "BEGIN:VEVENT\n" +
                "SUMMARY:Product Launch Keynote\n" +
                "DESCRIPTION:Main presentation on new Android features and product updates.\n" +
                "LOCATION:Auditorium Main Hall / Stream Live\n" +
                "DTSTART:20260810T140000Z\n" +
                "DTEND:20260810T153000Z\n" +
                "END:VEVENT\n" +
                "BEGIN:VEVENT\n" +
                "SUMMARY:Flight to Tech Conference\n" +
                "DESCRIPTION:Flight AA204 Departure Terminal 2.\n" +
                "LOCATION:SFO International Airport\n" +
                "DTSTART:20260815T090000Z\n" +
                "DTEND:20260815T120000Z\n" +
                "END:VEVENT\n" +
                "END:VCALENDAR";

        btnLoadSample.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etIcsContent.setText(sampleICS);
            }
        });

        builder.setPositiveButton("Import Events", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String content = etIcsContent.getText().toString();
                if (!content.trim().isEmpty()) {
                    List<CalendarEvent> imported = ICSParser.parseICS(content);
                    if (!imported.isEmpty()) {
                        calendarHelper.importICSEvents(imported);
                        Toast.makeText(MainActivity.this, "Successfully imported " + imported.size() + " calendar events!", Toast.LENGTH_SHORT).show();
                        loadCalendarData();
                    } else {
                        Toast.makeText(MainActivity.this, "No valid events found in ICS format.", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showAddEventDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_event, null);
        builder.setView(view);

        final EditText etTitle = view.findViewById(R.id.etTitle);
        final EditText etLocation = view.findViewById(R.id.etLocation);
        final EditText etDescription = view.findViewById(R.id.etDescription);
        final EditText etCalendarName = view.findViewById(R.id.etCalendarName);
        final CheckBox cbIsReminder = view.findViewById(R.id.cbIsReminder);
        final Spinner spinnerReminderTime = view.findViewById(R.id.spinnerReminderTime);

        String[] reminderOptions = {"5 minutes before", "15 minutes before", "30 minutes before", "1 hour before"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, reminderOptions);
        spinnerReminderTime.setAdapter(spinnerAdapter);
        spinnerReminderTime.setSelection(1); // Default 15 mins

        builder.setPositiveButton("Create", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String title = etTitle.getText().toString().trim();
                if (title.isEmpty()) {
                    title = "New Reminder Event";
                }

                String location = etLocation.getText().toString().trim();
                String desc = etDescription.getText().toString().trim();
                String calName = etCalendarName.getText().toString().trim();

                long startTime = System.currentTimeMillis() + (3600000); // 1 hour from now
                long endTime = startTime + 3600000;

                CalendarEvent event = new CalendarEvent(
                        System.currentTimeMillis(),
                        title,
                        desc,
                        location,
                        startTime,
                        endTime,
                        cbIsReminder.isChecked(),
                        calName.isEmpty() ? "Personal" : calName
                );

                int selectedPos = spinnerReminderTime.getSelectedItemPosition();
                int minutesBefore = 15;
                if (selectedPos == 0) minutesBefore = 5;
                else if (selectedPos == 2) minutesBefore = 30;
                else if (selectedPos == 3) minutesBefore = 60;
                event.setReminderMinutesBefore(minutesBefore);

                calendarHelper.addEvent(event);
                Toast.makeText(MainActivity.this, "Event added & reminder scheduled!", Toast.LENGTH_SHORT).show();
                loadCalendarData();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    @Override
    public void onEventClick(CalendarEvent event) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_event_detail, null);
        builder.setView(view);

        TextView tvTitle = view.findViewById(R.id.tvDetailTitle);
        TextView tvTime = view.findViewById(R.id.tvDetailTime);
        TextView tvLocation = view.findViewById(R.id.tvDetailLocation);
        TextView tvCalendar = view.findViewById(R.id.tvDetailCalendar);
        TextView tvDesc = view.findViewById(R.id.tvDetailDescription);

        tvTitle.setText(event.getTitle());
        tvTime.setText("📅 " + event.getFormattedDate() + "\n⏰ " + event.getFormattedTime());
        tvLocation.setText("📍 " + (event.getLocation().isEmpty() ? "No location specified" : event.getLocation()));
        tvCalendar.setText("📁 Calendar: " + event.getCalendarName());
        tvDesc.setText(event.getDescription().isEmpty() ? "No additional description." : event.getDescription());

        builder.setPositiveButton("Close", null);
        if (event.isReminder()) {
            builder.setNeutralButton("Test Notification Now", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    ReminderNotificationHelper.showNotification(
                            MainActivity.this,
                            "Reminder: " + event.getTitle(),
                            event.getFormattedTime() + " - " + event.getLocation(),
                            (int) event.getId()
                    );
                    Toast.makeText(MainActivity.this, "Triggered test reminder notification!", Toast.LENGTH_SHORT).show();
                }
            });
        }
        builder.show();
    }

    @Override
    public void onEventLongClick(final CalendarEvent event) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Event")
                .setMessage("Are you sure you want to remove '" + event.getTitle() + "'?")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        calendarHelper.removeEvent(event.getId());
                        Toast.makeText(MainActivity.this, "Event removed.", Toast.LENGTH_SHORT).show();
                        loadCalendarData();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
