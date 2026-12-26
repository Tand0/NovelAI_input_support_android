package com.github.tand0.naiview.memo;

import com.github.tand0.naiview.R;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.github.tand0.naiview.memo.CalculatorEngine.Key;

/** (C) 電卓の画面。計算そのものは CalculatorEngine が行う */
public class CalculateActivity extends BaseActivity {
    /** 電卓の計算をする部品 */
    private CalculatorEngine engine;
    /** 計算結果を出す大きい欄 */
    private TextView display;
    /** 式を出す小さい欄 */
    private TextView expression;
    /** M (メモリー)、G (GT)、E (エラー) の状態を出す欄 */
    private TextView indicator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentLayout(R.layout.activity_calculate);
        setupToolbar();
        findViewById(R.id.button_copy).setOnClickListener(v -> copy());
        findViewById(R.id.button_paste).setOnClickListener(v -> paste());
        engine = getMainApplication().getCalculator();
        display = findViewById(R.id.display);
        expression = findViewById(R.id.expression);
        indicator = findViewById(R.id.indicator);

        // どのキーかは、レイアウトの android:tag に書いてある
        ViewGroup keys = findViewById(R.id.keys);
        for (int i = 0; i < keys.getChildCount(); i++) {
            View button = keys.getChildAt(i);
            Key key = Key.valueOf(button.getTag().toString());
            button.setOnClickListener(v -> press(key));
        }
        showDisplay();
        if (savedInstanceState == null) {
            log(R.string.log_open_calculator);
        }
    }

    private void press(Key key) {
        boolean wasError = engine.isError();
        engine.press(key);
        showDisplay();
        if (engine.isError()) {
            if (!wasError) {
                log(R.string.log_calculator_error);
            }
        } else if (key == Key.EQUAL) {
            log(R.string.log_calculator_result,
                    engine.getExpressionText() + engine.getDisplayText());
        }
    }

    /** 表示している値をクリップボードに入れる (エラー中は何もしない) */
    private void copy() {
        if (engine.isError()) {
            return;
        }
        String text = engine.getValueText();
        getSystemService(ClipboardManager.class)
                .setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text));
        // コピーしたことはシステムが表示する (Android 13 以降)
    }

    /** クリップボードの数値を、入力した値として使う (エラー中は何もしない) */
    private void paste() {
        if (engine.isError()) {
            return;
        }
        ClipData clip = getSystemService(ClipboardManager.class).getPrimaryClip();
        CharSequence text = (clip == null || clip.getItemCount() == 0)
                ? null : clip.getItemAt(0).coerceToText(this);
        if (text == null || !engine.paste(text.toString())) {
            Toast.makeText(this, R.string.calculator_no_number, Toast.LENGTH_SHORT).show();
            return;
        }
        showDisplay();
    }

    private void showDisplay() {
        display.setText(engine.getDisplayText());
        expression.setText(engine.getExpressionText());
        StringBuilder builder = new StringBuilder();
        if (engine.hasMemory()) {
            builder.append("M  ");
        }
        if (engine.hasGrandTotal()) {
            builder.append("G  ");
        }
        if (engine.isError()) {
            builder.append("E  ");
        }
        indicator.setText(builder);
    }
}
