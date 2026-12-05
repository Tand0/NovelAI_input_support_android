package com.github.tand0.naiview;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.github.tand0.naiview.data.PromptType;
import com.github.tand0.naiview.databinding.FragmentBaseNgBinding;

/**
 * Prompt tab for the base undesired content (UC).
 * @author T.Ando
 */
public class PromptBaseNgFragment extends PromptAbstractFragment {

    /** binding */
    private FragmentBaseNgBinding binding;

    /**
     * constructor (required by the fragment framework)
     */
    public PromptBaseNgFragment() {
    }

    /**
     * Inflate the layout and register the token counter.
     * @param savedInstanceState saved state, or null
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = FragmentBaseNgBinding.inflate(getLayoutInflater());
        getTextPrompt().addTextChangedListener(myTextWatcher);
        super.onCreateNext();
    }

    /**
     * return the view inflated in {@link #onCreate(Bundle)}
     * @param inflater layout inflater
     * @param container parent view
     * @param savedInstanceState saved state, or null
     * @return root view
     */
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return binding.getRoot();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public EditText getTextPrompt() {
        return binding.textPromptUc;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public TextView getTokenView() {
        return binding.tokenView;
    }

    /**
     * {@inheritDoc}
     * @return {@link PromptType#P_BASE_NG}
     */
    @Override
    public PromptType getPromptType() {
        return PromptType.P_BASE_NG;
    }
}
