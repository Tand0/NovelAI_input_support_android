package com.github.tand0.naiview.memo;

import com.github.tand0.naiview.R;

import androidx.lifecycle.ViewModel;

/**
 * 開いているメモの状態
 * <p>画面を回転しても残り、メモ帳を閉じると (Undo / Redo の履歴ごと) 消える</p>
 */
public class MemoViewModel extends ViewModel {
    /** メモの ID (まだ保存していなければ Memo.NO_ID) */
    long memoId = Memo.NO_ID;
    /** 最後に保存した内容 */
    String savedText = "";
    /** Undo / Redo の履歴 (まだメモを読んでいなければ null) */
    UndoHistory history = null;
}
