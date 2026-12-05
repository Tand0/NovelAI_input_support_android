package com.github.tand0.naiview;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

/**
 * Holder of the log text shown in {@link MainActivity}.
 * One instance is owned by {@link MyApplication}.
 * @author T.Ando
 */
public class MainViewModel extends ViewModel {
    /**
     * log area
     */
    private final MutableLiveData<String> log = new MutableLiveData<>();

    /**
     * コンストラクタ
     */
    public MainViewModel() {
    }

    /**
     * ログを追加する。どのスレッドから呼んでもよい
     * (UIスレッド以外から呼ばれた場合はUIスレッドで追加する)
     * @param message message
     */
    public void appendLog(String message) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            // UIスレッドの内から呼ばれた場合
            appendLogForInner(message);
        } else {
            // UIスレッドの外から呼ばれた場合
            Handler mainHandler = new Handler(Looper.getMainLooper());
            // UIスレッドに入れて無理やり呼ぶ
            mainHandler.post(() -> appendLogForInner(message));
        }
    }

    /**
     * UIスレッド内でログを追加する。
     * ログは末尾の20000文字だけを残す
     * @param message メッセージ
     */
    private void appendLogForInner(String message) {
        final int len = 20000;

        String work = this.log.getValue();
        if (work == null) {
            work = "";
        }
        work = work + "\n" + message;
        if (len < work.length()) {
            work = work.substring(work.length() - len);
        }
        this.log.setValue(work);
    }

    /**
     * ログの取得
     * @return ログ
     */
    public LiveData<String> getLogLiveData() {
        return this.log;
    }

}
