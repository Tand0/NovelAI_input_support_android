package com.github.tand0.naiview.memo;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** メモを保存する sqlite (アプリの内部ストレージに置かれる) */
public class MemoDatabase extends SQLiteOpenHelper {
    /** sqlite のファイル名 */
    private static final String FILE_NAME = "memo.db";
    /** データベースのバージョン */
    private static final int VERSION = 1;

    /** メモのテーブル名 */
    private static final String TABLE = "memo";
    /** ID の列名 */
    private static final String ID = "_id";
    /** 作成時刻 (1970年からのミリ秒) の列名 */
    private static final String CREATED_AT = "created_at";
    /** 変更時刻 (1970年からのミリ秒) の列名 */
    private static final String UPDATED_AT = "updated_at";
    /** メモの内容の列名 */
    private static final String CONTENT = "content";

    /** 一覧のタイトルのために読む文字数 */
    private static final int PREVIEW_LENGTH = 1000;

    /** 一度に読む文字数。Android は1行2MBまでしか一度に読めないので、分割して読む */
    private static final int CHUNK_LENGTH = 200_000;

    public MemoDatabase(Context context) {
        super(context, FILE_NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + CREATED_AT + " INTEGER NOT NULL, "
                + UPDATED_AT + " INTEGER NOT NULL, "
                + CONTENT + " TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // まだバージョン1しか無い
    }

    /**
     * メモの一覧を、変更時刻の新しい順に読む
     * @return メモの一覧 (内容は先頭だけ)
     */
    public List<Memo> list() {
        List<Memo> result = new ArrayList<>();
        String sql = "SELECT " + ID + ", " + CREATED_AT + ", " + UPDATED_AT
                + ", substr(" + CONTENT + ", 1, " + PREVIEW_LENGTH + ") FROM " + TABLE
                + " ORDER BY " + UPDATED_AT + " DESC, " + ID + " DESC";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                result.add(new Memo(cursor.getLong(0), cursor.getLong(1),
                        cursor.getLong(2), cursor.getString(3)));
            }
        }
        return result;
    }

    /**
     * メモの内容をロードする
     * @param id メモの ID
     * @return メモの内容 (メモが無ければ null)
     */
    public String load(long id) {
        StringBuilder builder = new StringBuilder();
        for (int start = 1; ; start += CHUNK_LENGTH) {
            String sql = "SELECT substr(" + CONTENT + ", " + start + ", " + CHUNK_LENGTH + ") FROM "
                    + TABLE + " WHERE " + ID + " = " + id;
            try (Cursor cursor = getReadableDatabase().rawQuery(sql, null)) {
                if (!cursor.moveToFirst()) {
                    return null;
                }
                String chunk = cursor.getString(0);
                if (chunk.isEmpty()) {
                    return builder.toString();
                }
                builder.append(chunk);
            }
        }
    }

    /**
     * メモを保存する
     * @param id メモの ID (新規なら Memo.NO_ID)
     * @param content メモの内容
     * @return 保存したメモの ID
     */
    public long save(long id, String content) {
        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put(CONTENT, content);
        values.put(UPDATED_AT, now);
        SQLiteDatabase db = getWritableDatabase();
        if (id != Memo.NO_ID
                && db.update(TABLE, values, ID + " = ?", new String[]{Long.toString(id)}) > 0) {
            return id;
        }
        values.put(CREATED_AT, now);
        return db.insertOrThrow(TABLE, null, values);
    }

    /**
     * メモを削除する
     * @param id メモの ID
     */
    public void delete(long id) {
        getWritableDatabase().delete(TABLE, ID + " = ?", new String[]{Long.toString(id)});
    }
}
