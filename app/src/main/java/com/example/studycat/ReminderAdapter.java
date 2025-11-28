package com.example.studycat;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ReminderAdapter extends RecyclerView.Adapter<ReminderAdapter.ViewHolder> {

    private Context context;
    private List<Reminder> reminders;
    private DatabaseHelper dbHelper;

    public ReminderAdapter(Context context, List<Reminder> reminders) {
        this.context = context;
        this.reminders = reminders;
        dbHelper = new DatabaseHelper(context);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.reminder_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Reminder reminder = reminders.get(position);

        // Hiển thị dữ liệu
        holder.tvTitle.setText(reminder.getTitle());
        holder.tvTime.setText(reminder.getTime());

        // ⚠️ Tạm tháo listener trước khi setChecked để tránh trigger sai
        holder.switchActive.setOnCheckedChangeListener(null);
        holder.switchActive.setChecked(reminder.isActive());

        // Bật/Tắt nhắc nhở
        holder.switchActive.setOnCheckedChangeListener((buttonView, isChecked) -> {
            reminder.setActive(isChecked);
            dbHelper.updateReminderStatus(reminder.getId(), isChecked);

            if (isChecked) {
                // Set lại alarm nếu bật
                AlarmHelper.setAlarm(context, reminder);
            } else {
                // Hủy alarm nếu tắt
                AlarmHelper.cancelAlarm(context, reminder.getId());
            }
        });

        // Xử lý xóa nhắc nhở
        holder.btnDelete.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                Reminder r = reminders.get(pos);

                // Hủy alarm trước khi xóa
                AlarmHelper.cancelAlarm(context, r.getId());

                // Xóa trong database
                dbHelper.deleteReminder(r.getId());

                // Xóa trong list và cập nhật RecyclerView
                reminders.remove(pos);
                notifyItemRemoved(pos);
                notifyItemRangeChanged(pos, reminders.size());
            }
        });
    }

    @Override
    public int getItemCount() {
        return reminders.size();
    }


        public static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvTime;
            Switch switchActive;
            ImageButton btnDelete;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tvReminderTitle);  // fix id đúng với XML
                tvTime = itemView.findViewById(R.id.tvReminderTime);
                switchActive = itemView.findViewById(R.id.switchReminder);
                btnDelete = itemView.findViewById(R.id.btnDeleteReminder);
            }
        }

    }

