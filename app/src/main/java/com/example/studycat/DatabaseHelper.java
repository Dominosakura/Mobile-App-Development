package com.example.studycat;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;
import android.util.Log;
import android.content.ContentValues;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static String DB_NAME = "studycat.db";
    private static String DB_PATH = "";
    private SQLiteDatabase myDatabase;
    private final Context myContext;

    // Constructor
    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, 1);
        this.myContext = context;
        DB_PATH = context.getApplicationInfo().dataDir + "/databases/";

        // Copy database nếu chưa có
        copyDatabase();

        // Log kiểm tra DB đã tồn tại chưa
        java.io.File dbFile = new java.io.File(DB_PATH + DB_NAME);
        Log.d("DB", "DB file exists: " + dbFile.exists());


        createTagsTableIfNotExists();


        createTasksTableIfNotExists();


        createRemindersTableIfNotExists();



    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Database đã có sẵn trong assets, không cần tạo lại
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Upgrade DB nếu cần
    }

    // ---------------------------
    // Copy database từ assets
    // ---------------------------
    private void copyDatabase() {
        try {
            java.io.File dbFile = new java.io.File(DB_PATH + DB_NAME);
            if (!dbFile.exists()) {
                this.getReadableDatabase(); // tạo folder databases nếu chưa có
                InputStream is = myContext.getAssets().open(DB_NAME);
                OutputStream os = new FileOutputStream(DB_PATH + DB_NAME);

                byte[] buffer = new byte[1024];
                int length;
                while ((length = is.read(buffer)) > 0) {
                    os.write(buffer, 0, length);
                }

                os.flush();
                os.close();
                is.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ---------------------------
    // SHA-256 hash mật khẩu
    // ---------------------------
    public static String sha256(String base) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(base.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();
            for (int i = 0; i < hash.length; i++) {
                String hex = Integer.toHexString(0xff & hash[i]);
                if(hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch(Exception ex){
            throw new RuntimeException(ex);
        }
    }

    // ---------------------------
    // User management
    // ---------------------------
    public boolean checkUser(String email, String password) {
        myDatabase = this.getReadableDatabase();
        String hashedPassword = sha256(password);

        String query = "SELECT * FROM Users WHERE Email=? AND PasswordHash=?";
        Cursor cursor = myDatabase.rawQuery(query, new String[]{email, hashedPassword});
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public boolean checkEmailExists(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT * FROM Users WHERE Email = ?";
        Cursor cursor = db.rawQuery(query, new String[]{email});
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        db.close();
        return exists;
    }

    public void updatePasswordByEmail(String email, String newPassword) {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            String hashedPassword = sha256(newPassword);

            ContentValues values = new ContentValues();
            values.put("PasswordHash", hashedPassword);

            int rows = db.update("Users", values, "Email=?", new String[]{email});
            if (rows > 0) {
                Log.d("DB_UPDATE", "Cập nhật mật khẩu thành công cho: " + email);
            } else {
                Log.d("DB_UPDATE", "Không tìm thấy email để cập nhật: " + email);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }
    }

    public String getFullNameByEmail(String email) {
        String fullName = null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;

        try {
            String query = "SELECT FullName FROM Users WHERE Email = ?";
            cursor = db.rawQuery(query, new String[]{email});

            if (cursor != null && cursor.moveToFirst()) {
                fullName = cursor.getString(0);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }

        return fullName;
    }

    public String getAvatarByEmail(String email) {
        String avatar = null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;

        try {
            String query = "SELECT Avatar FROM Users WHERE Email = ?";
            cursor = db.rawQuery(query, new String[]{email});

            if (cursor != null && cursor.moveToFirst()) {
                avatar = cursor.getString(0);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }

        return avatar;
    }

    public void updateFullNameByEmail(String email, String newFullName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("FullName", newFullName);
        db.update("Users", values, "Email=?", new String[]{email});
        db.close();
    }

    public void updateAvatarByEmail(String email, String avatarLink) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("Avatar", avatarLink);
        db.update("Users", values, "Email=?", new String[]{email});
        db.close();
    }

    public int getUserIdByEmail(String email) {
        int userId = -1;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;

        try {
            cursor = db.rawQuery("SELECT UserID FROM Users WHERE Email = ?", new String[]{email});
            if (cursor != null && cursor.moveToFirst()) {
                userId = cursor.getInt(0);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }

        return userId;
    }

    // ---------------------------
    // Tags management
    // ---------------------------
    private void createTagsTableIfNotExists() {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS Tags (" +
                    "TagID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "UserID INTEGER, " +
                    "TagName NVARCHAR(50) NOT NULL, " +
                    "Color NVARCHAR(20), " +
                    "FOREIGN KEY(UserID) REFERENCES Users(UserID))");

            Log.d("DB_INIT", "✅ Bảng Tags đã tồn tại hoặc được tạo mới (không thêm dữ liệu mẫu)");
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }
    }


    public Cursor getTagsByUserId(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT * FROM Tags WHERE UserID = ?";
        return db.rawQuery(query, new String[]{String.valueOf(userId)});
    }

    // ---------------------------
    // Tasks management
    // ---------------------------
    private void createTasksTableIfNotExists() {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS Tasks (" +
                    "TaskID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "UserID INTEGER, " +
                    "TagID INTEGER, " +
                    "Title NVARCHAR(255) NOT NULL, " +
                    "Description NVARCHAR(500), " +
                    "DueDate DATETIME NOT NULL, " +
                    "IsCompleted INTEGER DEFAULT 0, " +
                    "StartDate DATETIME DEFAULT CURRENT_TIMESTAMP, " +
                    "CompletedDate DATETIME, " +
                    "FOREIGN KEY(UserID) REFERENCES Users(UserID), " +
                    "FOREIGN KEY(TagID) REFERENCES Tags(TagID))");

            Log.d("DB_INIT", "✅ Bảng Tasks đã được tạo nếu chưa tồn tại");

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }
    }

    // ---------------------------
// Thêm Task mới


    // ---------------------------
// Lấy danh sách Task theo UserID
// ---------------------------
    public Cursor getTasksByUserId(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT t.TaskID, t.Title, t.Description,t.CompletedDate, t.StartDate, t.DueDate, t.IsCompleted, tg.TagName, tg.Color " +
                "FROM Tasks t LEFT JOIN Tags tg ON t.TagID = tg.TagID " +
                "WHERE t.UserID = ?";
        return db.rawQuery(query, new String[]{String.valueOf(userId)});
    }




    // ---------------------------
// Xóa Task theo TaskID
// ---------------------------
    public void
    deleteTask(int taskId) {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.delete("Tasks", "TaskID=?", new String[]{String.valueOf(taskId)});
            Log.d("DB_TASK", "Task ID " + taskId + " deleted");
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }
    }

    // 🔹 Trả về danh sách tên tag của user (để gợi ý trong AutoCompleteTextView)
    public ArrayList<String> getTagNamesByUserId(int userId) {
        ArrayList<String> tags = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;

        try {
            cursor = db.rawQuery("SELECT TagName FROM Tags WHERE UserID=?", new String[]{String.valueOf(userId)});
            if (cursor.moveToFirst()) {
                do {
                    tags.add(cursor.getString(0));
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }

        return tags;
    }



    // Lấy tagId từ tên tag
    public int getTagIdByName(int userId, String tagName) {
        int tagId = -1;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT TagID FROM Tags WHERE UserID=? AND TagName=?",
                new String[]{String.valueOf(userId), tagName});
        if (cursor != null && cursor.moveToFirst()) {
            tagId = cursor.getInt(0);
            cursor.close();
        }
        return tagId;
    }

    // Thêm task mới
    public void addTask(int userId, int tagId, String title, String description, String dueDate) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("UserID", userId);
        values.put("TagID", tagId);
        values.put("Title", title);
        values.put("Description", description);
        values.put("DueDate", dueDate);
        values.put("IsCompleted", 0);
        db.insert("Tasks", null, values);
        db.close();
    }

    // Cập nhật trạng thái task
    public void updateTaskCompletion(int taskId, int completed) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("IsCompleted", completed);
        db.update("Tasks", values, "TaskID=?", new String[]{String.valueOf(taskId)});
        db.close();
    }

    public Cursor getTasksByUserIdAndTagName(int userId, String tagName) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT t.* FROM Tasks t " +
                "JOIN Tags g ON t.TagID = g.TagID " +
                "WHERE t.UserID = ? AND g.TagName = ?";
        return db.rawQuery(query, new String[]{String.valueOf(userId), tagName});
    }

    public Cursor getRemindersByUserId(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT * FROM Reminders WHERE UserID = ?";
        return db.rawQuery(query, new String[]{String.valueOf(userId)});
    }
    // Reminders management
// ---------------------------
    private void createRemindersTableIfNotExists() {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS Reminders (" +
                    "ReminderID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "UserID INTEGER, " +
                    "Title NVARCHAR(100), " +
                    "ReminderTime TEXT NOT NULL, " +
                    "IsActive INTEGER DEFAULT 1, " +
                    "FOREIGN KEY(UserID) REFERENCES Users(UserID))");
            Log.d("DB_INIT", "✅ Bảng Reminders đã được tạo nếu chưa tồn tại");
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }
    }

    // ---------------------------
// Thêm reminder mới
// ---------------------------
    public void addReminder(int userId, String title, String reminderTime) {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            ContentValues values = new ContentValues();
            values.put("UserID", userId);
            values.put("Title", title);
            values.put("ReminderTime", reminderTime);
            values.put("IsActive", 1);
            db.insert("Reminders", null, values);
            Log.d("DB_REMINDER", "✅ Thêm reminder: " + title + " lúc " + reminderTime);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }
    }



    // ---------------------------
// Xóa reminder theo ID
// ---------------------------
    public void deleteReminder(int reminderId) {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.delete("Reminders", "ReminderID=?", new String[]{String.valueOf(reminderId)});
            Log.d("DB_REMINDER", "🗑️ Xóa reminder ID " + reminderId);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            db.close();
        }
    }

    // ---------------------------
// Cập nhật trạng thái bật/tắt reminder
// ---------------------------
    public void updateReminderStatus(int reminderId, boolean isActive) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("IsActive", isActive ? 1 : 0);
        db.update("Reminders", values, "ReminderID=?", new String[]{String.valueOf(reminderId)});
        db.close();
    }


    public List<Reminder> getAllReminders(int userId) {
        List<Reminder> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM Reminders WHERE UserID=?", new String[]{String.valueOf(userId)});
        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow("ReminderID"));
                String title = cursor.getString(cursor.getColumnIndexOrThrow("Title"));
                String time = cursor.getString(cursor.getColumnIndexOrThrow("ReminderTime"));
                boolean isActive = cursor.getInt(cursor.getColumnIndexOrThrow("IsActive")) == 1;
                list.add(new Reminder(id, title, time, isActive));
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return list;
    }

    // Trong class DatabaseHelper
    public int getLastReminderId(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT id FROM reminders WHERE user_id = ? ORDER BY id DESC LIMIT 1",
                new String[]{String.valueOf(userId)}
        );
        int id = -1;
        if (cursor.moveToFirst()) {
            id = cursor.getInt(0);
        }
        cursor.close();
        db.close();
        return id;
    }

    // 🔹 Đếm số nhiệm vụ hoàn thành
    public int getCompletedTaskCount(int userId) {
        int count = 0;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(
                    "SELECT COUNT(*) FROM Tasks WHERE UserID = ? AND IsCompleted = 1",
                    new String[]{String.valueOf(userId)}
            );
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (cursor != null) cursor.close();
        }
        return count;
    }



    // 🔹 Lọc task theo user + khoảng thời gian + từ khóa tìm kiếm (tùy chọn)
    public Cursor getTasksByUserAndDateRange(int userId, String startDate, String endDate, String keyword) {
        SQLiteDatabase db = this.getReadableDatabase();

        // Xây dựng câu truy vấn động
        StringBuilder query = new StringBuilder("SELECT * FROM Tasks WHERE UserID = ?");
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));

        // Nếu có startDate và endDate thì lọc theo khoảng thời gian
        if (!TextUtils.isEmpty(startDate) && !TextUtils.isEmpty(endDate)) {
            query.append(" AND date(DueDate) BETWEEN date(?) AND date(?)");
            args.add(startDate);
            args.add(endDate);
        } else if (!TextUtils.isEmpty(startDate)) {
            query.append(" AND date(DueDate) >= date(?)");
            args.add(startDate);
        } else if (!TextUtils.isEmpty(endDate)) {
            query.append(" AND date(DueDate) <= date(?)");
            args.add(endDate);
        }

        // Nếu có keyword thì thêm điều kiện tìm kiếm tiêu đề
        if (!TextUtils.isEmpty(keyword)) {
            query.append(" AND Title LIKE ?");
            args.add("%" + keyword + "%");
        }

        // Sắp xếp theo ngày đến hạn (nếu cần)
        query.append(" ORDER BY date(DueDate) ASC");

        // Thực thi truy vấn
        return db.rawQuery(query.toString(), args.toArray(new String[0]));
    }


    // Bật tắt toàn bộ thông báo của user
    public void setAllRemindersActive(int userId, boolean isActive) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("IsActive", isActive ? 1 : 0); // BIT 1 = bật, 0 = tắt
        db.update("Reminders", cv, "UserID=?", new String[]{String.valueOf(userId)});
    }


    public void updateTaskCompletionWithDate(int taskId, int isCompleted, String completedDate) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("IsCompleted", isCompleted);
        values.put("CompletedDate", completedDate); // Nếu null => reset
        db.update("Tasks", values, "TaskID=?", new String[]{String.valueOf(taskId)});
    }





}
