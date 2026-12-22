package com.github.tand0.naiview.prompt;

import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.github.tand0.naiview.MyApplication;

/**
 * Base class of the prompt tabs in {@link PromptActivity}.
 * Each tab edits one {@link PromptType} held by {@link MyApplication}.
 * The text is loaded on resume and saved on pause.
 * @author T.Ando
 */
public abstract class PromptAbstractFragment extends Fragment {

    /**
     * constructor (required by the fragment framework)
     */
    public PromptAbstractFragment() {
    }

    /**
     * on create
     * @param savedInstanceState saved state, or null
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    /**
     * hook called by subclasses at the end of their onCreate(). Does nothing by default.
     */
    protected void onCreateNext() {
    }

    /**
     * on resume. Load the prompt into the text area.
     */
    @Override
    public void onResume() {
        super.onResume();
        this.onLoad();
    }

    /**
     * Load the prompt from the application into the text area.
     */
    public void onLoad() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        MyApplication a = (MyApplication) activity.getApplication();
        if (a == null) {
            return;
        }
        getTextPrompt().setText(getText(a));
    }

    /**
     * on pause. Save the text area into the application.
     */
    @Override
    public void onPause() {
        super.onPause();
        onSave();
    }

    /**
     * Save the text area into the application.
     */
    public void onSave() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        MyApplication a = (MyApplication) activity.getApplication();
        setText(a, getTextPrompt().getText().toString());
    }

    /**
     * get the text area of the prompt
     * @return text area
     */
    public abstract EditText getTextPrompt();

    /**
     * get the view which shows the token count
     * @return token count view
     */
    public abstract TextView getTokenView();

    /**
     * get prompt
     * @param a application
     * @return prompt
     */
    public String getText(MyApplication a) {
        return a.getPromptValue(getPromptType());
    }

    /**
     * set prompt
     * @param a application
     * @param text prompt
     */
    public void setText(MyApplication a, String text) {
        a.setPromptValue(getPromptType(), text);
    }

    /**
     * get prompt type
     * @return always prompt type
     */
    public abstract PromptType getPromptType();

    /**
     * Updates the token count view when the prompt is edited.
     * The count is an approximation: the number of alphanumeric words.
     */
    protected final TextWatcher myTextWatcher = new TextWatcher() {

        /**
         * not used
         * @param s text
         * @param start start
         * @param count count
         * @param after after
         */
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            //EMPTY
        }

        /**
         * not used
         * @param s text
         * @param start start
         * @param before before
         * @param count count
         */
        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            //EMPTY
        }

        /**
         * update the token count
         * @param s edited text
         */
        @Override
        public void afterTextChanged(Editable s) {
            String[] ans = s.toString().replaceAll("[^0-9a-zA-Z]"," ").split("\\s+");
            int id = getPromptType().getIdLong();
            String index = "token= " + ans.length + "/255:" + getResources().getString(id);
            getTokenView().setText(index);
        }
    };
}
