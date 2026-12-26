package com.github.tand0.naiview.memo;

import com.github.tand0.naiview.R;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Undo / Redo の履歴 (Android に依存しない)
 * <p>全文を何個も持つと重いので、変更のあった部分だけを保持する</p>
 */
public class UndoHistory {
    /** 保持する変更の数 */
    static final int MAX_CHANGES = 20;

    /** 1回の変更。start の位置の before を after に置き換えた、という意味 */
    public static class Change {
        /** 変更した位置 (先頭からの文字数) */
        public final int start;
        /** 変更前の文字列 */
        public final String before;
        /** 変更後の文字列 */
        public final String after;

        Change(int start, String before, String after) {
            this.start = start;
            this.before = before;
            this.after = after;
        }
    }

    /** Undo で戻せる変更 (新しいものが先頭) */
    private final Deque<Change> undoStack = new ArrayDeque<>();
    /** Redo でやり直せる変更 (新しいものが先頭) */
    private final Deque<Change> redoStack = new ArrayDeque<>();

    /** 最後に記録したときの全文 */
    private String text;

    /**
     * コンストラクタ
     * @param text 最初の全文
     */
    public UndoHistory(String text) {
        this.text = text;
    }

    /**
     * 変更後の全文を渡して、前回との差分を1回の変更として記録する (同じなら何もしない)
     * @param newText 変更後の全文
     */
    public void record(String newText) {
        if (newText.equals(text)) {
            return;
        }
        int max = Math.min(text.length(), newText.length());
        int head = 0; // 先頭から一致する文字数
        while (head < max && text.charAt(head) == newText.charAt(head)) {
            head++;
        }
        int tail = 0; // 末尾から一致する文字数
        while (tail < max - head
                && text.charAt(text.length() - 1 - tail) == newText.charAt(newText.length() - 1 - tail)) {
            tail++;
        }
        undoStack.push(new Change(head,
                text.substring(head, text.length() - tail),
                newText.substring(head, newText.length() - tail)));
        if (undoStack.size() > MAX_CHANGES) {
            undoStack.removeLast(); // 一番古いものを捨てる
        }
        redoStack.clear();
        text = newText;
    }

    /**
     * 1つ戻す
     * @return 画面に適用する変更 (戻せなければ null)
     */
    public Change undo() {
        if (undoStack.isEmpty()) {
            return null;
        }
        Change change = undoStack.pop();
        redoStack.push(change);
        return apply(new Change(change.start, change.after, change.before));
    }

    /**
     * 1つやり直す
     * @return 画面に適用する変更 (やり直せなければ null)
     */
    public Change redo() {
        if (redoStack.isEmpty()) {
            return null;
        }
        Change change = redoStack.pop();
        undoStack.push(change);
        return apply(change);
    }

    private Change apply(Change change) {
        text = text.substring(0, change.start) + change.after
                + text.substring(change.start + change.before.length());
        return change;
    }

    /** @return 最後に記録したときの全文 */
    public String getText() {
        return text;
    }

    /** @return 戻せるなら true */
    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /** @return やり直せるなら true */
    public boolean canRedo() {
        return !redoStack.isEmpty();
    }
}
