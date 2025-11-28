package com.example.studycat;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.SearchView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class Tab3Fragment extends Fragment {

    private DatabaseHelper dbHelper;
    private int userId;
    private LinearLayout containerTasks;
    private TextView tvEmpty, tvOverallPercent, tvSelectedDate;
    private ProgressBar progressOverall;
    private RadioGroup radioGroupPeriod;
    private Button btnPieChart, btnBarChart;
    private SearchView searchView;
    private PieChart pieChart;
    private BarChart barChart;
    private final List<TaskStatusItem> processedTasks = new ArrayList<>();
    private Calendar selectedCalendar = Calendar.getInstance();

    public Tab3Fragment() {}

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        dbHelper = new DatabaseHelper(context);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_tab3, container, false);

        containerTasks = view.findViewById(R.id.containerTasks);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvOverallPercent = view.findViewById(R.id.tvOverallPercent);
        progressOverall = view.findViewById(R.id.progressOverall);
        radioGroupPeriod = view.findViewById(R.id.radioGroupPeriod);
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate);
        btnPieChart = view.findViewById(R.id.btnPieChart);
        btnBarChart = view.findViewById(R.id.btnBarChart);
        searchView = view.findViewById(R.id.searchViewTasks);
        pieChart = view.findViewById(R.id.viewPieChart);
        barChart = view.findViewById(R.id.viewBarChart);

        SharedPreferences prefs = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        String email = prefs.getString("email", null);
        if (email != null) {
            userId = dbHelper.getUserIdByEmail(email);
        }

        setupListeners();
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        updateDataBasedOnSelection();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateDataBasedOnSelection();
    }

    private long convertDateToMillis(String dateString) {
        if (dateString == null || dateString.isEmpty()) return 0;
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(dateString).getTime();
        } catch (ParseException e1) {
            try {
                return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(dateString).getTime();
            } catch (ParseException e2) {
                Log.e("Tab3Fragment", getString(R.string.stats_log_error_parse_date, dateString), e2);
            }
        }
        return 0;
    }

    private long getStartOfDay(long timestamp) {
        if (timestamp <= 0) return 0;
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timestamp);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    private long[] getWeekStartEnd(Calendar calendar) {
        Calendar cal = (Calendar) calendar.clone();
        cal.set(Calendar.DAY_OF_WEEK, cal.getFirstDayOfWeek());
        long start = getStartOfDay(cal.getTimeInMillis());
        cal.add(Calendar.WEEK_OF_YEAR, 1);
        cal.add(Calendar.DAY_OF_YEAR, -1);
        long end = getStartOfDay(cal.getTimeInMillis());
        return new long[]{start, end};
    }

    private long[] getMonthStartEnd(Calendar calendar) {
        Calendar cal = (Calendar) calendar.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        long start = getStartOfDay(cal.getTimeInMillis());
        cal.add(Calendar.MONTH, 1);
        cal.add(Calendar.DAY_OF_MONTH, -1);
        long end = getStartOfDay(cal.getTimeInMillis());
        return new long[]{start, end};
    }

    private void setupListeners() {
        searchView.setQueryHint(getString(R.string.stats_search_hint));
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String query) { filterAndDisplayTasks(query); return true; }
            @Override public boolean onQueryTextChange(String newText) { filterAndDisplayTasks(newText); return true; }
        });

        tvSelectedDate.setOnClickListener(v -> showDatePickerDialog());

        radioGroupPeriod.setOnCheckedChangeListener((group, checkedId) -> {
            tvSelectedDate.setVisibility(checkedId == R.id.radioAll ? View.GONE : View.VISIBLE);
            updateDataBasedOnSelection();
        });

        btnPieChart.setOnClickListener(v -> showPieChart());
        btnBarChart.setOnClickListener(v -> showBarChart());
    }

    private void showDatePickerDialog() {
        new DatePickerDialog(
                requireContext(),
                (view, year, month, dayOfMonth) -> {
                    selectedCalendar.set(Calendar.YEAR, year);
                    selectedCalendar.set(Calendar.MONTH, month);
                    selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDataBasedOnSelection();
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void updateDataBasedOnSelection() {
        int selectedId = radioGroupPeriod.getCheckedRadioButtonId();
        long filterStart = 0;
        long filterEnd = Long.MAX_VALUE;
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        String displayText;

        if (selectedId == R.id.radioDay) {
            filterStart = getStartOfDay(selectedCalendar.getTimeInMillis());
            filterEnd = filterStart;
            displayText = getString(R.string.stats_filter_display_day, sdf.format(selectedCalendar.getTime()));
        } else if (selectedId == R.id.radioWeek) {
            long[] week = getWeekStartEnd(selectedCalendar);
            filterStart = week[0];
            filterEnd = week[1];
            displayText = getString(R.string.stats_filter_display_week, sdf.format(new Date(filterStart)), sdf.format(new Date(filterEnd)));
        } else if (selectedId == R.id.radioMonth) {
            long[] month = getMonthStartEnd(selectedCalendar);
            filterStart = month[0];
            filterEnd = month[1];
            displayText = getString(R.string.stats_filter_display_month,
                    String.valueOf(selectedCalendar.get(Calendar.MONTH) + 1),
                    String.valueOf(selectedCalendar.get(Calendar.YEAR)));
        } else { // radioAll
            displayText = getString(R.string.stats_filter_display_all);
        }

        tvSelectedDate.setText(displayText);
        refreshAllData(filterStart, filterEnd);
    }

    private void refreshAllData(long filterStart, long filterEnd) {
        if (getContext() == null) return;
        processedTasks.clear();
        Cursor cursor = dbHelper.getTasksByUserId(userId);
        long now = System.currentTimeMillis();

        // Lấy các chuỗi trạng thái từ resource một lần để tái sử dụng
        String statusCompletedLate = getString(R.string.task_status_completed_late);
        String statusCompletedOnTime = getString(R.string.task_status_completed_on_time);
        String statusCompletedEarly = getString(R.string.task_status_completed_early);
        String statusOverdue = getString(R.string.task_status_overdue);
        String statusInProgress = getString(R.string.task_status_in_progress);

        if (cursor != null && cursor.moveToFirst()) {
            do {
                long start = convertDateToMillis(cursor.getString(cursor.getColumnIndexOrThrow("StartDate")));
                long originalDue = convertDateToMillis(cursor.getString(cursor.getColumnIndexOrThrow("DueDate")));

                long taskStart = getStartOfDay(start);
                long taskEnd = getStartOfDay(originalDue);
                if (filterStart > 0 && (taskStart > filterEnd || taskEnd < filterStart)) {
                    continue;
                }

                String title = cursor.getString(cursor.getColumnIndexOrThrow("Title"));
                int isCompleted = cursor.getInt(cursor.getColumnIndexOrThrow("IsCompleted"));
                long completedDate = convertDateToMillis(cursor.getString(cursor.getColumnIndexOrThrow("CompletedDate")));

                long dueForOverdueCheck = originalDue > 0 ? originalDue + TimeUnit.DAYS.toMillis(1) - 1 : 0;
                int progress;
                String status;

                if (isCompleted == 1) {
                    progress = 100;
                    if (completedDate > 0 && dueForOverdueCheck > 0 && completedDate > dueForOverdueCheck) {
                        status = statusCompletedLate;
                    } else if (isSameDay(completedDate, originalDue)) {
                        status = statusCompletedOnTime;
                    } else {
                        status = statusCompletedEarly;
                    }
                } else {
                    if (dueForOverdueCheck > 0 && now > dueForOverdueCheck) {
                        status = statusOverdue;
                        progress = 0;
                    } else {
                        status = statusInProgress;
                        long startOfDayNow = getStartOfDay(now);
                        long startOfDayStart = getStartOfDay(start);
                        long startOfDayDue = getStartOfDay(originalDue);

                        if (startOfDayNow < startOfDayStart || startOfDayStart <= 0 || startOfDayDue < startOfDayStart) {
                            progress = 0;
                        } else {
                            long totalDuration = startOfDayDue - startOfDayStart;
                            long elapsedDuration = startOfDayNow - startOfDayStart;
                            progress = (totalDuration > 0) ? (int) (100.0 * elapsedDuration / totalDuration) : 0;
                        }
                        progress = Math.min(Math.max(progress, 0), 99);
                    }
                }
                processedTasks.add(new TaskStatusItem(title, progress, status));
            } while (cursor.moveToNext());
            cursor.close();
        }

        filterAndDisplayTasks(searchView.getQuery().toString());
    }

    private boolean isSameDay(long time1, long time2) {
        if (time1 <= 0 || time2 <= 0) return false;
        return getStartOfDay(time1) == getStartOfDay(time2);
    }

    private void filterAndDisplayTasks(String query) {
        if (getContext() == null) return;
        containerTasks.removeAllViews();

        List<TaskStatusItem> filteredTasks = getCurrentlyFilteredTasks();

        if (filteredTasks.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            progressOverall.setProgress(0);
            tvOverallPercent.setText("0%");
        } else {
            tvEmpty.setVisibility(View.GONE);
            long totalProgress = filteredTasks.stream().mapToLong(task -> task.progress).sum();
            for (TaskStatusItem task : filteredTasks) {
                containerTasks.addView(createTaskView(task));
            }
            int overall = (int) (totalProgress / filteredTasks.size());
            progressOverall.setProgress(overall);
            tvOverallPercent.setText(String.format(Locale.getDefault(), "%d%%", overall));
        }

        if (pieChart.getVisibility() == View.VISIBLE) showPieChart();
        if (barChart.getVisibility() == View.VISIBLE) showBarChart();
    }

    private View createTaskView(TaskStatusItem task) {
        View taskView = LayoutInflater.from(getContext()).inflate(R.layout.item_task_stat, containerTasks, false);
        TextView tvTitle = taskView.findViewById(R.id.tvTaskTitle);
        ProgressBar progressBar = taskView.findViewById(R.id.pbTask);
        TextView tvPercent = taskView.findViewById(R.id.tvTaskPercent);
        TextView tvStatus = taskView.findViewById(R.id.tvTaskStatus);

        tvTitle.setText(task.title);
        progressBar.setProgress(task.progress);
        tvPercent.setText(String.format(Locale.getDefault(), "%d%%", task.progress));
        tvStatus.setText(getString(R.string.task_status_label, task.status));

        int color = getStatusColor(task.status);
        progressBar.setProgressTintList(ColorStateList.valueOf(color));
        tvStatus.setTextColor(color);

        return taskView;
    }

    private List<TaskStatusItem> getCurrentlyFilteredTasks() {
        List<TaskStatusItem> filteredList = new ArrayList<>();
        String query = searchView.getQuery().toString().toLowerCase().trim();
        if (TextUtils.isEmpty(query)) {
            filteredList.addAll(processedTasks);
        } else {
            for (TaskStatusItem item : processedTasks) {
                if (item.title.toLowerCase().contains(query)) {
                    filteredList.add(item);
                }
            }
        }
        return filteredList;
    }

    private int getStatusColor(String status) {
        if (status.equals(getString(R.string.task_status_in_progress))) return 0xFFFFC107;
        if (status.equals(getString(R.string.task_status_overdue))) return 0xFFD32F2F;
        if (status.equals(getString(R.string.task_status_completed_early))) return 0xFF64B5F6;
        if (status.equals(getString(R.string.task_status_completed_on_time))) return 0xFF4CAF50;
        if (status.equals(getString(R.string.task_status_completed_late))) return 0xFFFFA000;
        return 0xFF9E9E9E; // Default
    }

    private void updateChart(boolean isPieChart) {
        pieChart.setVisibility(isPieChart ? View.VISIBLE : View.GONE);
        barChart.setVisibility(isPieChart ? View.GONE : View.VISIBLE);

        List<TaskStatusItem> currentTasks = getCurrentlyFilteredTasks();
        if (currentTasks.isEmpty()) {
            pieChart.clear();
            barChart.clear();
            return;
        }

        String statusInProgress = getString(R.string.task_status_in_progress);
        String statusOverdue = getString(R.string.task_status_overdue);
        String statusCompletedEarly = getString(R.string.task_status_completed_early);
        String statusCompletedOnTime = getString(R.string.task_status_completed_on_time);
        String statusCompletedLate = getString(R.string.task_status_completed_late);

        long inProgressCount = currentTasks.stream().filter(t -> t.status.equals(statusInProgress)).count();
        long overdueCount = currentTasks.stream().filter(t -> t.status.equals(statusOverdue)).count();
        long completedEarlyCount = currentTasks.stream().filter(t -> t.status.equals(statusCompletedEarly)).count();
        long completedOnTimeCount = currentTasks.stream().filter(t -> t.status.equals(statusCompletedOnTime)).count();
        long completedLateCount = currentTasks.stream().filter(t -> t.status.equals(statusCompletedLate)).count();

        String labelInProgress = getString(R.string.chart_label_in_progress);
        String labelOverdue = getString(R.string.chart_label_overdue);
        String labelCompletedEarly = getString(R.string.chart_label_completed_early);
        String labelCompletedOnTime = getString(R.string.chart_label_completed_on_time);
        String labelCompletedLate = getString(R.string.chart_label_completed_late);

        if (isPieChart) {
            List<PieEntry> entries = new ArrayList<>();
            List<Integer> colors = new ArrayList<>();
            if (inProgressCount > 0) { entries.add(new PieEntry(inProgressCount, labelInProgress)); colors.add(getStatusColor(statusInProgress)); }
            if (overdueCount > 0) { entries.add(new PieEntry(overdueCount, labelOverdue)); colors.add(getStatusColor(statusOverdue)); }
            if (completedEarlyCount > 0) { entries.add(new PieEntry(completedEarlyCount, labelCompletedEarly)); colors.add(getStatusColor(statusCompletedEarly)); }
            if (completedOnTimeCount > 0) { entries.add(new PieEntry(completedOnTimeCount, labelCompletedOnTime)); colors.add(getStatusColor(statusCompletedOnTime)); }
            if (completedLateCount > 0) { entries.add(new PieEntry(completedLateCount, labelCompletedLate)); colors.add(getStatusColor(statusCompletedLate)); }

            if (entries.isEmpty()) { pieChart.clear(); pieChart.invalidate(); return; }
            PieDataSet dataSet = new PieDataSet(entries, "");
            setupPieChart(new PieData(dataSet), colors);
        } else {
            final String[] labels = { labelInProgress, labelOverdue, labelCompletedEarly, labelCompletedOnTime, labelCompletedLate };
            List<BarEntry> entries = new ArrayList<>();
            List<Integer> colors = new ArrayList<>();
            entries.add(new BarEntry(0, inProgressCount)); colors.add(getStatusColor(statusInProgress));
            entries.add(new BarEntry(1, overdueCount)); colors.add(getStatusColor(statusOverdue));
            entries.add(new BarEntry(2, completedEarlyCount)); colors.add(getStatusColor(statusCompletedEarly));
            entries.add(new BarEntry(3, completedOnTimeCount)); colors.add(getStatusColor(statusCompletedOnTime));
            entries.add(new BarEntry(4, completedLateCount)); colors.add(getStatusColor(statusCompletedLate));

            BarDataSet dataSet = new BarDataSet(entries, getString(R.string.chart_dataset_label));
            setupBarChart(new BarData(dataSet), colors, labels);
        }
    }

    private void showPieChart() { updateChart(true); }
    private void showBarChart() { updateChart(false); }

    private void setupPieChart(PieData data, List<Integer> colors) {
        PieDataSet dataSet = (PieDataSet) data.getDataSet();
        dataSet.setColors(colors);
        dataSet.setValueTextSize(12f);
        pieChart.setData(data);
        pieChart.getDescription().setEnabled(false);
        pieChart.setEntryLabelTextSize(10f);
        pieChart.animateY(1000);
        pieChart.invalidate();
    }

    private void setupBarChart(BarData data, List<Integer> colors, String[] labels) {
        BarDataSet dataSet = (BarDataSet) data.getDataSetByIndex(0);
        dataSet.setColors(colors);
        dataSet.setValueTextSize(12f);
        barChart.setData(data);
        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setGranularityEnabled(true);
        xAxis.setLabelCount(labels.length);
        barChart.getDescription().setEnabled(false);
        barChart.getAxisRight().setEnabled(false);
        barChart.animateY(1000);
        barChart.invalidate();
    }

    private static class TaskStatusItem {
        String title;
        int progress;
        String status;
        TaskStatusItem(String title, int progress, String status) {
            this.title = title;
            this.progress = progress;
            this.status = status;
        }
    }
}
