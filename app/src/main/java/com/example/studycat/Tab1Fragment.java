package com.example.studycat;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.Html;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.CheckBox;

import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar; // THAY ĐỔI: Import Calendar
import java.util.Locale;

import yuku.ambilwarna.AmbilWarnaDialog;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.animation.BounceInterpolator;

import jp.wasabeef.richeditor.RichEditor;

public class Tab1Fragment extends Fragment {

    private LinearLayout tagContainer, taskContainer;
    private int selectedColor = Color.GRAY;
    private DatabaseHelper dbHelper;
    private int userId = -1;
    private ArrayAdapter<String> tagAdapter;
    private ArrayList<String> userTags;
    private String selectedTag = null;

    // Biến để lưu ngày được chọn từ CalendarView
    private String selectedDueDate;


    public Tab1Fragment() {}

    // ... (các hàm onAttach, reloadData, onCreateView, onViewCreated, onResume giữ nguyên) ...
    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        Log.e("Tincoder", "Fragment 1 attached");
    }

    public void reloadData() {
        Toast.makeText(getActivity(), R.string.toast_reloaded_fragment_1, Toast.LENGTH_SHORT).show();
    }



    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tab1, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tagContainer = view.findViewById(R.id.tagContainer);
        taskContainer = view.findViewById(R.id.taskContainer);
        dbHelper = new DatabaseHelper(requireContext());

        SharedPreferences prefs = requireContext().getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        String email = prefs.getString("email", null);
        if (email != null) userId = dbHelper.getUserIdByEmail(email);

        loadUserTags();
        loadUserTasks();

        ImageButton fab = view.findViewById(R.id.fabAddTask);
        if (fab != null) fab.setOnClickListener(v -> showAddTaskDialogWithRichEditor());

        ImageButton btnCalendar = view.findViewById(R.id.btnCalendar);
        if (btnCalendar != null) btnCalendar.setOnClickListener(v -> showCalendarDialog());

        SearchView searchView = view.findViewById(R.id.searchViewTasks);
        searchView.setQueryHint(getString(R.string.search_hint_tasks));
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                loadUserTasks(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                loadUserTasks(newText);
                return true;
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadUserTags();
        loadUserTasks();
    }


    // ... (hàm loadUserTags giữ nguyên) ...
    private void loadUserTags() {
        tagContainer.removeAllViews();
        userTags = new ArrayList<>();

        ImageButton addButton = new ImageButton(requireContext());
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(100, 100);
        addParams.setMargins(8, 0, 8, 0);
        addButton.setLayoutParams(addParams);
        addButton.setBackgroundResource(R.drawable.bg_circle_tag);
        addButton.setImageResource(R.drawable.ic_add);
        addButton.setColorFilter(Color.WHITE);
        addButton.setOnClickListener(v -> showAddTagDialog());
        tagContainer.addView(addButton, 0);

        if (userId == -1) return;

        Cursor cursor = dbHelper.getTagsByUserId(userId);
        if (cursor != null && cursor.moveToFirst()) {
            do {
                String tagName = cursor.getString(cursor.getColumnIndexOrThrow("TagName"));
                String colorHex = cursor.getString(cursor.getColumnIndexOrThrow("Color"));
                userTags.add(tagName);

                Button tagButton = new Button(requireContext());
                tagButton.setText(tagName);
                tagButton.setAllCaps(false);
                tagButton.setPadding(16, 8, 16, 8);
                tagButton.setTextSize(14);
                tagButton.setBackgroundResource(R.drawable.bg_tag_add);
                tagButton.setTextColor(Color.parseColor("#2E3A59"));

                if (colorHex != null && !colorHex.isEmpty()) {
                    try {
                        int color = Color.parseColor(colorHex);
                        tagButton.setBackgroundColor(color);
                        tagButton.setTextColor(getContrastColor(color));
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

                tagButton.setOnClickListener(v -> {
                    if (selectedTag != null && selectedTag.equals(tagName)) {
                        selectedTag = null;
                        Toast.makeText(requireContext(), R.string.toast_tag_filter_off, Toast.LENGTH_SHORT).show();
                    } else {
                        selectedTag = tagName;
                        String message = getString(R.string.toast_tag_filter_on, tagName);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                    updateTagHighlight();
                    loadUserTasks();
                });

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMargins(8, 0, 8, 0);
                tagButton.setLayoutParams(params);
                tagContainer.addView(tagButton);
            } while (cursor.moveToNext());
            cursor.close();
        }

        tagAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                userTags);

        updateTagHighlight();
    }
    // ... (hàm loadUserTasks đã được sửa ở lần trước, giữ nguyên) ...
    private void loadUserTasks() {
        loadUserTasks(null);
    }

    private void loadUserTasks(String keyword) {
        taskContainer.removeAllViews();
        if (userId == -1) return;

        Cursor cursor;
        if (selectedTag == null) {
            cursor = dbHelper.getTasksByUserId(userId);
        } else {
            cursor = dbHelper.getTasksByUserIdAndTagName(userId, selectedTag);
        }

        if (cursor != null && cursor.moveToFirst()) {
            do {
                String title = cursor.getString(cursor.getColumnIndexOrThrow("Title"));
                if (keyword != null && !keyword.trim().isEmpty()
                        && !title.toLowerCase().contains(keyword.toLowerCase())) {
                    continue;
                }

                final int taskId = cursor.getInt(cursor.getColumnIndexOrThrow("TaskID"));
                String dueDate = cursor.getString(cursor.getColumnIndexOrThrow("DueDate"));
                int completed = cursor.getInt(cursor.getColumnIndexOrThrow("IsCompleted"));
                String description = cursor.getString(cursor.getColumnIndexOrThrow("Description"));

                // Inflate layout cho từng item task
                View taskItemView = LayoutInflater.from(requireContext()).inflate(R.layout.item_task, taskContainer, false);

                CheckBox cb = taskItemView.findViewById(R.id.taskCheckbox);
                TextView tvDate = taskItemView.findViewById(R.id.taskDate);
                ImageButton btnDelete = taskItemView.findViewById(R.id.btnDeleteTask);
                ImageButton btnDetails = taskItemView.findViewById(R.id.btnTaskDetails); // Nút xem chi tiết

                cb.setText(title);
                cb.setChecked(completed == 1);
                tvDate.setText(dueDate);


                btnDetails.setOnClickListener(v -> {
                    if (description != null && !description.trim().isEmpty()) {
                        showDescriptionDialog(title, description);
                    } else {
                        Toast.makeText(getContext(), getString(R.string.no_description_toast), Toast.LENGTH_SHORT).show();
                    }
                });

                // Sự kiện cho nút xóa
                btnDelete.setOnClickListener(v -> {
                    new AlertDialog.Builder(requireContext())
                            .setTitle(R.string.dialog_title_delete_task)
                            .setMessage(R.string.dialog_message_delete_task)
                            .setPositiveButton(R.string.delete, (dialog, which) -> {
                                dbHelper.deleteTask(taskId);
                                loadUserTasks(keyword);
                                Toast.makeText(requireContext(), R.string.toast_task_deleted, Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton(R.string.cancel, null)
                            .show();
                });

                // Sự kiện chỉ dành cho CheckBox
                cb.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    if (isChecked) {
                        String completedDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                                .format(System.currentTimeMillis());
                        // Giả sử bạn có hàm updateTaskCompletionWithDate
                        dbHelper.updateTaskCompletionWithDate(taskId, 1, completedDate);

                        // Hiệu ứng mèo nhảy
                        View successView = LayoutInflater.from(requireContext()).inflate(R.layout.success, null);
                        AlertDialog dialog = new AlertDialog.Builder(requireContext()).setView(successView).create();
                        dialog.show();
                        ImageView catImage = successView.findViewById(R.id.img_cat_happy);
                        ObjectAnimator jumpAnim = ObjectAnimator.ofFloat(catImage, "translationY", 0, -60f);
                        jumpAnim.setDuration(500);
                        jumpAnim.setRepeatCount(ValueAnimator.INFINITE);
                        jumpAnim.setRepeatMode(ValueAnimator.REVERSE);
                        jumpAnim.setInterpolator(new BounceInterpolator());
                        jumpAnim.start();
                        new Handler().postDelayed(dialog::dismiss, 2000);
                    } else {
                        dbHelper.updateTaskCompletionWithDate(taskId, 0, null);
                    }
                });

                taskContainer.addView(taskItemView);

            } while (cursor.moveToNext());
            cursor.close();
        }
    }

    // ... (code ở trên) ...
    private void showAddTaskDialogWithRichEditor() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_task, null);
        EditText etTaskName = dialogView.findViewById(R.id.etTaskName);
        AutoCompleteTextView actvTag = dialogView.findViewById(R.id.actvTag);
        RichEditor mEditor = dialogView.findViewById(R.id.editor);
        CalendarView calendarView = dialogView.findViewById(R.id.calendarView);

        // === THAY ĐỔI: Không đặt ngày mặc định nữa ===
        // Khởi tạo ngày được chọn là null.
        // Chỉ khi người dùng nhấn vào lịch thì biến này mới có giá trị.
        selectedDueDate = null;

        // Lắng nghe sự kiện khi người dùng chọn ngày khác
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            // Lưu lại ngày được chọn, tháng bắt đầu từ 0 nên cần +1
            selectedDueDate = dayOfMonth + "/" + (month + 1) + "/" + year;
        });

        // ... (phần cấu hình RichEditor và các nút giữ nguyên) ...
        mEditor.setEditorHeight(200);
        mEditor.setEditorFontSize(18);
        mEditor.setPadding(10, 10, 10, 10);
        mEditor.setPlaceholder(getString(R.string.hint_task_description));

        dialogView.findViewById(R.id.action_bold).setOnClickListener(v -> mEditor.setBold());
        dialogView.findViewById(R.id.action_italic).setOnClickListener(v -> mEditor.setItalic());
        dialogView.findViewById(R.id.action_underline).setOnClickListener(v -> mEditor.setUnderline());
        dialogView.findViewById(R.id.action_strikethrough).setOnClickListener(v -> mEditor.setStrikeThrough());
        dialogView.findViewById(R.id.action_align_left).setOnClickListener(v -> mEditor.setAlignLeft());
        dialogView.findViewById(R.id.action_align_center).setOnClickListener(v -> mEditor.setAlignCenter());
        dialogView.findViewById(R.id.action_align_right).setOnClickListener(v -> mEditor.setAlignRight());
        dialogView.findViewById(R.id.action_bullet).setOnClickListener(v -> mEditor.setBullets());
        dialogView.findViewById(R.id.action_number).setOnClickListener(v -> mEditor.setNumbers());
        dialogView.findViewById(R.id.action_undo).setOnClickListener(v -> mEditor.undo());
        dialogView.findViewById(R.id.action_redo).setOnClickListener(v -> mEditor.redo());


        // ... (phần cấu hình AutoCompleteTextView giữ nguyên) ...
        ArrayList<String> tagList = dbHelper.getTagNamesByUserId(userId);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, tagList);
        actvTag.setAdapter(adapter);
        actvTag.setThreshold(0);
        actvTag.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) actvTag.showDropDown();
        });


        final AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setTitle(R.string.dialog_title_add_new_task)
                .setPositiveButton(R.string.ok, null)
                .setNegativeButton(R.string.cancel, (d, which) -> d.dismiss())
                .create();

        dialog.setOnShowListener(d -> {
            Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positiveButton.setOnClickListener(view -> {
                String taskName = etTaskName.getText().toString().trim();
                String tagName = actvTag.getText().toString().trim();
                String descriptionHtml = mEditor.getHtml();
                boolean isValid = true;

                etTaskName.setError(null);
                actvTag.setError(null);

                if (taskName.isEmpty()) {
                    etTaskName.setError(getString(R.string.toast_task_name_required));
                    isValid = false;
                }

                if (tagName.isEmpty()) {
                    actvTag.setError(getString(R.string.toast_tag_name_required));
                    isValid = false;
                }

                // === THAY ĐỔI: Thêm kiểm tra ngày có được chọn hay không ===
                if (selectedDueDate == null) {
                    // Nếu người dùng chưa chọn ngày nào, hiển thị lỗi
                    Toast.makeText(getContext(), getString(R.string.toast_due_date_required), Toast.LENGTH_LONG).show();
                    isValid = false;
                } else {
                    // Chỉ kiểm tra ngày trong quá khứ nếu người dùng đã chọn một ngày
                    Calendar today = Calendar.getInstance();
                    today.set(Calendar.HOUR_OF_DAY, 0);
                    today.set(Calendar.MINUTE, 0);
                    today.set(Calendar.SECOND, 0);
                    today.set(Calendar.MILLISECOND, 0);

                    // Chuyển đổi selectedDueDate từ String sang Calendar để so sánh
                    try {
                        SimpleDateFormat sdf = new SimpleDateFormat("d/M/yyyy", Locale.getDefault());
                        Calendar selectedCal = Calendar.getInstance();
                        selectedCal.setTime(sdf.parse(selectedDueDate));
                        selectedCal.set(Calendar.HOUR_OF_DAY, 0);
                        selectedCal.set(Calendar.MINUTE, 0);
                        selectedCal.set(Calendar.SECOND, 0);
                        selectedCal.set(Calendar.MILLISECOND, 0);

                        if (selectedCal.before(today)) {
                            Toast.makeText(getContext(), getString(R.string.toast_due_date_invalid), Toast.LENGTH_LONG).show();
                            isValid = false;
                        }
                    } catch (Exception e) {
                        e.printStackTrace(); // Lỗi parse ngày
                    }
                }
                // === KẾT THÚC THAY ĐỔI ===

                if (isValid) {
                    int tagId = dbHelper.getTagIdByName(userId, tagName);
                    if (tagId == -1) {
                        actvTag.setError(getString(R.string.toast_tag_not_exist));
                        return;
                    }

                    dbHelper.addTask(userId, tagId, taskName, descriptionHtml, selectedDueDate);
                    loadUserTasks();
                    Toast.makeText(requireContext(), R.string.toast_task_added, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                }
            });
        });

        dialog.show();
    }

    // Không cần hàm updateSelectedDueDate nữa vì đã xử lý trực tiếp
    // ... (các hàm còn lại giữ nguyên) ...


    // === THAY ĐỔI: Thêm hàm helper để cập nhật biến ngày ===
    private void updateSelectedDueDate(Calendar cal) {
        selectedDueDate = cal.get(Calendar.DAY_OF_MONTH) + "/" + (cal.get(Calendar.MONTH) + 1) + "/" + cal.get(Calendar.YEAR);
    }

    // ... (các hàm còn lại giữ nguyên) ...



    private void showDescriptionDialog(String title, String descriptionHtml) {
        // Nên tạo một layout riêng cho dialog này để dễ tùy chỉnh, ví dụ "dialog_show_description.xml"
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.show_description, null);
        TextView tvTitle = dialogView.findViewById(R.id.tvTaskTitle);
        TextView tvDescription = dialogView.findViewById(R.id.tvTaskDescription);
        Button btnClose = dialogView.findViewById(R.id.btnClose);

        tvTitle.setText(title);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            tvDescription.setText(Html.fromHtml(descriptionHtml, Html.FROM_HTML_MODE_COMPACT));
        } else {
            tvDescription.setText(Html.fromHtml(descriptionHtml));
        }

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        if(dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showAddTagDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_tag, null);
        EditText etTagName = dialogView.findViewById(R.id.etTagName);
        TextView colorPreview = dialogView.findViewById(R.id.colorPreview);
        selectedColor = Color.GRAY;
        colorPreview.setBackgroundColor(selectedColor);
        colorPreview.setTextColor(getContrastColor(selectedColor));

        dialogView.findViewById(R.id.colorOrange).setOnClickListener(v -> selectColor(Color.parseColor("#FFA500"), colorPreview));
        dialogView.findViewById(R.id.colorBlue).setOnClickListener(v -> selectColor(Color.BLUE, colorPreview));
        dialogView.findViewById(R.id.colorGray).setOnClickListener(v -> selectColor(Color.GRAY, colorPreview));
        dialogView.findViewById(R.id.colorMore).setOnClickListener(v -> openColorPicker(colorPreview));

        new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setTitle(R.string.dialog_title_add_new_tag)
                .setPositiveButton(R.string.ok, (d, which) -> {
                    String tagName = etTagName.getText().toString().trim();
                    if (!tagName.isEmpty()) {
                        saveTagToDatabase(tagName, selectedColor);
                        loadUserTags();
                        Toast.makeText(requireContext(), R.string.toast_tag_added, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, (d, which) -> d.dismiss())
                .show();
    }


    private void showCalendarDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.calendar, null);
        new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setTitle(R.string.dialog_title_calendar)
                .create()
                .show();
    }

    private void saveTagToDatabase(String tagName, int color) {
        if (userId == -1) return;
        String colorHex = String.format("#%06X", (0xFFFFFF & color));
        android.content.ContentValues values = new android.content.ContentValues();
        values.put("UserID", userId);
        values.put("TagName", tagName);
        values.put("Color", colorHex);
        dbHelper.getWritableDatabase().insert("Tags", null, values);
    }

    private void selectColor(int color, TextView preview) {
        selectedColor = color;
        preview.setBackgroundColor(color);
        preview.setTextColor(getContrastColor(color));
    }

    private void openColorPicker(TextView preview) {
        AmbilWarnaDialog picker = new AmbilWarnaDialog(requireContext(), selectedColor, new AmbilWarnaDialog.OnAmbilWarnaListener() {
            @Override public void onOk(AmbilWarnaDialog dialog, int color) {
                selectColor(color, preview);
            }
            @Override public void onCancel(AmbilWarnaDialog dialog) {}
        });
        picker.show();
    }

    private int getContrastColor(int color) {
        double y = (299 * Color.red(color) + 587 * Color.green(color) + 114 * Color.blue(color)) / 1000;
        return y >= 128 ? Color.BLACK : Color.WHITE;
    }

    private void updateTagHighlight() {
        for (int i = 0; i < tagContainer.getChildCount(); i++) {
            View child = tagContainer.getChildAt(i);
            if (child instanceof Button) {
                Button tagBtn = (Button) child;
                String tagName = tagBtn.getText().toString();
                if (tagName.equals(selectedTag)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        tagBtn.setForeground(getResources().getDrawable(R.drawable.bg_tag_selected_border, null));
                    }
                    tagBtn.animate().scaleX(1.1f).scaleY(1.1f).setDuration(150).start();
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        tagBtn.setForeground(null);
                    }
                    tagBtn.animate().scaleX(1.0f).scaleY(1.0f).setDuration(150).start();
                }
            }
        }
    }
}
