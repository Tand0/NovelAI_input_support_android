package com.github.tand0.naiview;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.widget.AppCompatSeekBar;

/**
 * Seek bar with a title and a decimal value display.
 * <p>
 * The value is an integer between np_minValue and np_maxValue in steps of np_step.
 * It is displayed divided by 10^np_digit (e.g. value 125 with digit 2 is shown as "1.25").
 * </p>
 * @author T.Ando
 */
public class DoubleSeekBarView extends android.widget.FrameLayout {
    /** default value (np_defaultValue) */
    private int mDefaultValue = 10;
    /** max value (np_maxValue) */
    private int mMaxValue = 100;
    /** min value (np_minValue) */
    private int mMinValue = 0;
    /** step of the value (np_step) */
    private int mStep = 1;
    /** number of decimal digits of the display (np_digit) */
    private int mDigit = 2;
    /** seek bar */
    private AppCompatSeekBar seekbar;
    /** value display */
    private TextView textView;
    /** title display */
    private TextView titleView;

    /**
     * constructor used by the layout inflater
     * @param context context
     * @param attrs attributes
     */
    public DoubleSeekBarView(Context context, AttributeSet attrs) {
        this(context, attrs, 0, 0);
    }

    /**
     * constructor
     * @param context context
     * @param attrs attributes
     * @param defStyleAttr default style attribute
     * @param defStyleRes default style resource
     */
    public DoubleSeekBarView(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init(context, attrs, defStyleAttr, defStyleRes);
    }

    /**
     * read the attributes and inflate the child views
     * @param context context
     * @param attrs attributes
     * @param defStyleAttr default style attribute
     * @param defStyleRes default style resource
     */
    private void init(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        String mTitle;
        try (TypedArray ta = context.obtainStyledAttributes(
                attrs, R.styleable.DoubleSeekBarView, defStyleAttr, defStyleRes)) {
            mMinValue = ta.getInt(R.styleable.DoubleSeekBarView_np_minValue, mMinValue);
            mMaxValue = ta.getInt(R.styleable.DoubleSeekBarView_np_maxValue, mMaxValue);
            mDefaultValue = ta.getInt(R.styleable.DoubleSeekBarView_np_defaultValue, mDefaultValue);
            mStep = ta.getInt(R.styleable.DoubleSeekBarView_np_step, mStep);
            mDigit = ta.getInt(R.styleable.DoubleSeekBarView_np_digit, mDigit);
            mTitle = ta.getString(R.styleable.DoubleSeekBarView_np_title);
            //ta.recycle();
        }
        LayoutInflater inflater = LayoutInflater.from(context);
        inflater.inflate(R.layout.double_seekbar_views, this, true);
        //
        seekbar = findViewById(R.id.seekbar);
        textView = findViewById(R.id.seekbar_value);
        titleView = findViewById(R.id.seekbar_title);
        if ((seekbar == null) || (textView == null) || (titleView == null)) {
            return;
        }
        seekbar.setMax((mMaxValue - mMinValue) / mStep);
        seekbar.setProgress((mDefaultValue - mMinValue) / mStep);
        seekbar.setEnabled(this.isEnabled());
        seekbar.setOnSeekBarChangeListener(listener);
        if (mTitle == null) {
            titleView.setVisibility(View.GONE);
        } else {
            titleView.setText(mTitle);
            titleView.setVisibility(View.VISIBLE);
        }
        updateTextView();
    }

    /**
     * update the value display
     */
    private void updateTextView() {
        String result = getDisplayValue();
        textView.setText(result);
    }

    /**
     * get the displayed value
     * @return value divided by 10^digit as text, or "**" if the views are not ready
     */
    public String getDisplayValue() {
        if ((textView == null) || (seekbar == null)) {
            return "**";
        }
        double dValue = (seekbar.getProgress() * mStep) + mMinValue;
        String result;
        if (0 < mDigit) {
            dValue = dValue / Math.pow(10, mDigit);
            String format = "%." + mDigit + "f";
            result = String.format(format, dValue);
        } else {
            result = "" + (int) dValue;
        }
        return result;
    }

    /**
     * getter for the title view
     * @return title view
     */
    public TextView getTitleView() {
        return this.titleView;
    }

    /**
     * get the current value
     * @return value (not divided by 10^digit)
     */
    public int getValue() {
        return getValue(seekbar.getProgress());
    }

    /**
     * convert a seek bar progress to a value
     * @param progress seek bar progress
     * @return value (not divided by 10^digit)
     */
    public int getValue(int progress) {
        return (progress * mStep) + mMinValue;
    }

    /**
     * set the value
     * @param progress value (not divided by 10^digit)
     */
    public void setValue(int progress) {
        seekbar.setProgress((progress - mMinValue) / mStep);
        updateTextView();
    }

    /**
     * listener of the inner seek bar: updates the display and calls the user listener
     */
    protected SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
        @Override
        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            updateTextView();
            if (seekBarChangeListener != null) {
                seekBarChangeListener.run(DoubleSeekBarView.this,getValue(progress),fromUser);
            }
        }

        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
            updateTextView();
        }
    };

    /**
     * enable / disable this view and the seek bar
     * @param enabled true to enable
     */
    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        seekbar.setEnabled(enabled);
    }

    /**
     * listener of value changes
     */
    public interface DoubleSeekBarListener {
        /**
         * called when the value is changed
         * @param sb this view
         * @param value new value (not divided by 10^digit)
         * @param fromUser true if changed by the user
         */
        void run(DoubleSeekBarView sb, int value, boolean fromUser);
    }

    /** user listener, or null */
    private DoubleSeekBarListener seekBarChangeListener = null;

    /**
     * set the listener of value changes
     * @param x listener, or null
     */
    public void setOnSeekBarChangeListener(DoubleSeekBarListener x) {
        this.seekBarChangeListener = x;
    }
}
