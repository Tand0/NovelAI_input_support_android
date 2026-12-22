package com.github.tand0.naiview.memo;

import com.github.tand0.naiview.R;

import java.nio.charset.StandardCharsets;

/** メモ1件 */
public class Memo {
    /** まだ保存していないメモの ID */
    public static final long NO_ID = -1;

    /** 容量警告を出すサイズ (100kbyte) */
    static final int WARNING_BYTES = 100 * 1024;

    /** ID */
    public final long id;
    /** 作成時刻 (1970年からのミリ秒) */
    public final long createdAt;
    /** 変更時刻 (1970年からのミリ秒) */
    public final long updatedAt;
    /** メモの内容 (一覧用に読んだ場合は先頭だけ) */
    public final String content;

    public Memo(long id, long createdAt, long updatedAt, String content) {
        this.id = id;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.content = content;
    }

    /**
     * 一覧に出すタイトル。先頭の空白 (全角スペースと空行を含む) を除いた1行目
     * @return タイトル (空白しか無いなら空文字)
     */
    public String getTitle() {
        String text = content.stripLeading();
        int end = 0;
        while (end < text.length() && text.charAt(end) != '\n' && text.charAt(end) != '\r') {
            end++;
        }
        return text.substring(0, end);
    }

    /**
     * UTF-8 で容量警告のサイズを超えているか
     * @param content メモの内容
     * @return 超えていれば true
     */
    public static boolean isTooLarge(String content) {
        return content.getBytes(StandardCharsets.UTF_8).length > WARNING_BYTES;
    }
}
