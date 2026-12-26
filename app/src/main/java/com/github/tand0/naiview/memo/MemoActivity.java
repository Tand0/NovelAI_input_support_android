package com.github.tand0.naiview.memo;

import com.github.tand0.naiview.R;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.database.SQLException;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** (E) メモ帳の画面 */
public class MemoActivity extends BaseActivity {
    /** 開くメモの ID を渡すときの名前 */
    public static final String EXTRA_ID = "memo_id";

    /** カーソル位置を保存するときの名前 */
    private static final String STATE_CURSOR = "cursor";

    /** 開いているメモの状態 (画面を回転しても残る) */
    private MemoViewModel memoViewModel;
    /** メモ本体 */
    private EditText memoText;
    /** 検索の行 */
    private View searchRow;
    /** 置換の行 */
    private View replaceRow;
    /** 検索する文字列の入力欄 */
    private EditText searchText;
    /** 置換後の文字列の入力欄 */
    private EditText replaceText;
    /** Undo ボタン (戻せる変更が無いときは押せなくする) */
    private View undoButton;
    /** Redo ボタン (やり直せる変更が無いときは押せなくする) */
    private View redoButton;

    /** 本体を削除したので、もう保存しない */
    private boolean deleted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentLayout(R.layout.activity_memo);
        memoText = findViewById(R.id.memo);
        searchRow = findViewById(R.id.search_row);
        replaceRow = findViewById(R.id.replace_row);
        searchText = findViewById(R.id.search_text);
        replaceText = findViewById(R.id.replace_text);
        undoButton = findViewById(R.id.button_undo);
        redoButton = findViewById(R.id.button_redo);

        memoViewModel = new ViewModelProvider(this).get(MemoViewModel.class);
        if (memoViewModel.history == null) {
            load(savedInstanceState);
        }
        memoText.setText(memoViewModel.history.getText());
        if (savedInstanceState != null) {
            int cursor = savedInstanceState.getInt(STATE_CURSOR);
            memoText.setSelection(Math.min(cursor, memoText.length()));
        }
        memoText.addTextChangedListener(new MemoWatcher());
        updateUndoButtons();

        findViewById(R.id.button_back).setOnClickListener(v -> finish());
        findViewById(R.id.button_save).setOnClickListener(v -> onSaveButton());
        undoButton.setOnClickListener(v -> undo());
        redoButton.setOnClickListener(v -> redo());
        findViewById(R.id.button_search).setOnClickListener(v -> toggleSearch(false));
        findViewById(R.id.button_replace).setOnClickListener(v -> toggleSearch(true));
        findViewById(R.id.button_share).setOnClickListener(v -> share());
        findViewById(R.id.button_copy).setOnClickListener(v -> copy());
        findViewById(R.id.button_cut).setOnClickListener(v -> cut());
        findViewById(R.id.button_paste).setOnClickListener(v -> paste());
        findViewById(R.id.button_delete).setOnClickListener(v -> deleteSelection());
        findViewById(R.id.button_delete_memo).setOnClickListener(v -> confirmDeleteMemo());
        findViewById(R.id.button_find_previous).setOnClickListener(v -> find(false));
        findViewById(R.id.button_find_next).setOnClickListener(v -> find(true));
        findViewById(R.id.button_replace_one).setOnClickListener(v -> replaceOne());
        findViewById(R.id.button_replace_all).setOnClickListener(v -> replaceAll());
    }

    // ---- 読み込みと保存 ----

    /** メモを読み込む (画面の回転では呼ばれない) */
    private void load(Bundle savedInstanceState) {
        long id = getIntent().getLongExtra(EXTRA_ID, Memo.NO_ID);
        if (savedInstanceState != null) {
            // アプリが裏で終了させられた後の復元。新規メモも保存済みなら ID がある
            id = savedInstanceState.getLong(EXTRA_ID, id);
        }
        String content = (id == Memo.NO_ID) ? null : getMainApplication().getMemoDatabase().load(id);
        if (content == null) {
            id = Memo.NO_ID;
            content = "";
            log(R.string.log_new_memo);
        } else {
            log(R.string.log_open_memo);
        }
        memoViewModel.memoId = id;
        memoViewModel.savedText = content;
        memoViewModel.history = new UndoHistory(content);
        if (Memo.isTooLarge(content)) {
            toast(R.string.memo_too_large);
            log(R.string.memo_too_large);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(EXTRA_ID, memoViewModel.memoId);
        outState.putInt(STATE_CURSOR, Math.max(0, memoText.getSelectionStart()));
    }

    /** 画面が遷移したら保存する */
    @Override
    protected void onPause() {
        super.onPause();
        recordChange();
        if (!deleted && isChanged()) {
            save();
        }
    }

    private boolean isChanged() {
        return !memoText.getText().toString().equals(memoViewModel.savedText);
    }

    private void onSaveButton() {
        if (isChanged()) {
            save();
        } else {
            toast(R.string.memo_not_changed);
        }
    }

    private void save() {
        String content = memoText.getText().toString();
        try {
            memoViewModel.memoId = getMainApplication().getMemoDatabase()
                    .save(memoViewModel.memoId, content);
            memoViewModel.savedText = content;
            toast(R.string.memo_saved);
            log(R.string.memo_saved);
        } catch (SQLException e) {
            // 空き容量が無い場合など
            toast(R.string.memo_save_failed);
            log(R.string.memo_save_failed);
        }
    }

    private void confirmDeleteMemo() {
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.memo_delete_confirm)
                .setPositiveButton(R.string.yes, (dialog, which) -> deleteMemo())
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void deleteMemo() {
        deleted = true;
        if (memoViewModel.memoId != Memo.NO_ID) {
            getMainApplication().getMemoDatabase().delete(memoViewModel.memoId);
        }
        toast(R.string.memo_deleted);
        log(R.string.memo_deleted);
        finish();
    }

    // ---- Undo / Redo ----

    /** メモ本体の変更を見張る */
    private class MemoWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            // 日本語入力の変換中は記録せず、確定したときに1回の変更として記録する
            if (BaseInputConnection.getComposingSpanStart(s) < 0) {
                recordChange();
            }
            updateUndoButtons();
        }
    }

    private void recordChange() {
        memoViewModel.history.record(memoText.getText().toString());
    }

    private void undo() {
        recordChange(); // 変換中の文字があれば、それも1回の変更とする
        apply(memoViewModel.history.undo());
    }

    private void redo() {
        recordChange();
        apply(memoViewModel.history.redo());
    }

    private void apply(UndoHistory.Change change) {
        if (change != null) {
            // history は変更済みなので、ここで MemoWatcher が呼ばれても二重には記録されない
            replaceRange(change.start, change.start + change.before.length(), change.after);
        }
        updateUndoButtons();
    }

    private void updateUndoButtons() {
        UndoHistory history = memoViewModel.history;
        boolean composing = !memoText.getText().toString().equals(history.getText());
        undoButton.setEnabled(composing || history.canUndo());
        redoButton.setEnabled(!composing && history.canRedo());
    }

    // ---- 選択範囲の操作 ----

    private int getSelectionMin() {
        return Math.max(0, Math.min(memoText.getSelectionStart(), memoText.getSelectionEnd()));
    }

    private int getSelectionMax() {
        return Math.max(0, Math.max(memoText.getSelectionStart(), memoText.getSelectionEnd()));
    }

    private String getSelectedText() {
        return memoText.getText().subSequence(getSelectionMin(), getSelectionMax()).toString();
    }

    private void replaceSelection(String text) {
        edit(getSelectionMin(), getSelectionMax(), text);
    }

    /** ボタンによる編集。文字入力とは混ぜずに、必ず1回の変更として記録する */
    private void edit(int start, int end, String text) {
        recordChange();
        replaceRange(start, end, text);
        recordChange();
        updateUndoButtons();
    }

    /** メモ本体の start から end までを text に置き換えて、その後ろにカーソルを置く */
    private void replaceRange(int start, int end, String text) {
        // キーボードは、カーソルのある単語を変換中として扱うことがあるので、解除しておく
        memoText.clearComposingText();
        memoText.getText().replace(start, end, text);
        memoText.setSelection(start + text.length());
        getSystemService(InputMethodManager.class).restartInput(memoText);
    }

    /** 選択したテキストを他のアプリに送る。選択が無ければ全部選択する */
    private void share() {
        if (memoText.length() == 0) {
            toast(R.string.memo_empty);
            return;
        }
        memoText.requestFocus();
        if (getSelectedText().isEmpty()) {
            memoText.selectAll();
        }
        Intent intent = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, getSelectedText());
        try {
            startActivity(Intent.createChooser(intent, null));
            log(R.string.log_share);
        } catch (RuntimeException e) {
            // 大きすぎるテキストは Android の制限で送れない
            toast(R.string.memo_share_failed);
            log(R.string.memo_share_failed);
        }
    }

    /** @return コピーできたら true */
    private boolean copy() {
        String text = getSelectedText();
        if (text.isEmpty()) {
            toast(R.string.memo_no_selection);
            return false;
        }
        try {
            getSystemService(ClipboardManager.class)
                    .setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text));
            return true;
        } catch (RuntimeException e) {
            toast(R.string.memo_copy_failed);
            return false;
        }
    }

    private void cut() {
        if (copy()) {
            replaceSelection("");
        }
    }

    private void paste() {
        ClipData clip = getSystemService(ClipboardManager.class).getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            toast(R.string.memo_no_clip);
            return;
        }
        replaceSelection(clip.getItemAt(0).coerceToText(this).toString());
    }

    private void deleteSelection() {
        if (getSelectedText().isEmpty()) {
            toast(R.string.memo_no_selection);
        } else {
            replaceSelection("");
        }
    }

    // ---- 検索と置換 ----

    /**
     * 検索欄を出す。もう一度押すと閉じる
     * @param withReplace 置換欄も出すなら true
     */
    private void toggleSearch(boolean withReplace) {
        boolean searching = searchRow.getVisibility() == View.VISIBLE;
        boolean replacing = replaceRow.getVisibility() == View.VISIBLE;
        boolean close = searching && replacing == withReplace;
        searchRow.setVisibility(close ? View.GONE : View.VISIBLE);
        replaceRow.setVisibility(close || !withReplace ? View.GONE : View.VISIBLE);
        (close ? memoText : searchText).requestFocus();
    }

    /**
     * 検索して、見つかった場所を選択する。端まで行ったら反対側の端から続ける
     * @param forward 次を探すなら true、前を探すなら false
     */
    private void find(boolean forward) {
        String text = memoText.getText().toString();
        String word = searchText.getText().toString();
        if (word.isEmpty()) {
            toast(R.string.search_empty);
            return;
        }
        int index;
        if (forward) {
            index = text.indexOf(word, getSelectionMax());
            if (index < 0) {
                index = text.indexOf(word);
            }
        } else {
            int from = getSelectionMin() - 1;
            index = (from < 0) ? -1 : text.lastIndexOf(word, from);
            if (index < 0) {
                index = text.lastIndexOf(word);
            }
        }
        if (index < 0) {
            toast(R.string.search_not_found);
            return;
        }
        memoText.requestFocus(); // フォーカスが無いと選択範囲が表示されない
        memoText.setSelection(index, index + word.length());
    }

    /** 選択中の検索結果を置換して、次を探す。検索結果が選択されていなければ探すだけ */
    private void replaceOne() {
        String word = searchText.getText().toString();
        if (!word.isEmpty() && getSelectedText().equals(word)) {
            replaceSelection(replaceText.getText().toString());
            if (!memoText.getText().toString().contains(word)) {
                return; // 最後の1個だった
            }
        }
        find(true);
    }

    private void replaceAll() {
        String text = memoText.getText().toString();
        String word = searchText.getText().toString();
        if (word.isEmpty()) {
            toast(R.string.search_empty);
            return;
        }
        int count = 0;
        for (int i = text.indexOf(word); i >= 0; i = text.indexOf(word, i + word.length())) {
            count++;
        }
        if (count == 0) {
            toast(R.string.search_not_found);
            return;
        }
        // 1回の Undo で戻せるように、全体を一度に置き換える
        edit(0, text.length(), text.replace(word, replaceText.getText().toString()));
        String message = getResources().getQuantityString(R.plurals.replaced, count, count);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void toast(@StringRes int message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
