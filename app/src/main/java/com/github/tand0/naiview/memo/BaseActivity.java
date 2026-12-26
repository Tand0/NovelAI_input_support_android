package com.github.tand0.naiview.memo;

import android.content.res.Configuration;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.github.tand0.naiview.MainViewModel;
import com.github.tand0.naiview.MyApplication;
import com.github.tand0.naiview.R;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** メモ帳と電卓の画面に共通する処理 (memo アプリから移植) */
public abstract class BaseActivity extends AppCompatActivity {
    /** ログに付ける時刻の書式 */
    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    /** ログを持つビューモデル (MyApplication が持っている) */
    protected MainViewModel mainViewModel;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mainViewModel = getMainApplication().getViewModel();
    }

    /** @return アプリケーション */
    protected MyApplication getMainApplication() {
        return (MyApplication) getApplication();
    }

    /**
     * 画面を設定する。ステータスバーやキーボードと重ならないように余白を付ける
     * @param layout レイアウト (一番外側の ID は main)
     */
    protected void setContentLayout(@LayoutRes int layout) {
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(layout);
        View main = findViewById(R.id.main);
        // ライトモードでは、ステータスバーの文字を黒くする
        boolean night = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), main);
        controller.setAppearanceLightStatusBars(!night);
        controller.setAppearanceLightNavigationBars(!night);
        ViewCompat.setOnApplyWindowInsetsListener(main, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    /**
     * レイアウトの toolbar (MaterialToolbar) をアクションバーにして、← (戻る) を表示する。
     * タイトルはマニフェストの android:label。setContentLayout の後に呼ぶ
     */
    protected void setupToolbar() {
        setSupportActionBar(findViewById(R.id.toolbar));
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
    }

    /** ← (戻る) を押したら、この画面を閉じる */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * ログを追加する
     * @param message 文字列リソース
     * @param args 文字列リソースに埋め込む値
     */
    protected void log(@StringRes int message, Object... args) {
        mainViewModel.appendLog(LocalTime.now().format(LOG_TIME) + " " + getString(message, args));
    }
}
