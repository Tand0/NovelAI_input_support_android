package com.github.tand0.naiview.adapter;


import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.github.tand0.naiview.PromptAbstractFragment;
import com.github.tand0.naiview.PromptBaseOkFragment;
import com.github.tand0.naiview.PromptBaseNgFragment;
import com.github.tand0.naiview.PromptCh01NgFragment;
import com.github.tand0.naiview.PromptCh01OkFragment;
import com.github.tand0.naiview.PromptCh02NgFragment;
import com.github.tand0.naiview.PromptCh02OkFragment;
import com.github.tand0.naiview.data.PromptType;

import java.util.ArrayList;
import java.util.List;

/**
 * prompt fragment adapter. Provides one tab per {@link PromptType}.
 * @author T.Ando
 */
public class PromptFragmentAdapter extends FragmentStateAdapter {

    /** fragment manager of the activity (to find the live fragments) */
    private final FragmentManager fragmentManager;

    /**
     * prompt fragment adapter constructor
     * @param fragment activity which hosts the pager
     */
    public PromptFragmentAdapter(FragmentActivity fragment) {
        super(fragment);
        fragmentManager = fragment.getSupportFragmentManager();
    }

    /**
     * create fragment
     * @param position fragment position
     * @return fragment
     */
    @NonNull
    @Override
    public Fragment createFragment(int position) {
        PromptAbstractFragment target = switch (position) {
            case 1 -> new PromptCh01OkFragment();
            case 2 -> new PromptCh02OkFragment();
            case 3 -> new PromptBaseNgFragment();
            case 4 -> new PromptCh01NgFragment();
            case 5 -> new PromptCh02NgFragment();
            default -> new PromptBaseOkFragment();
        };
        return target;
    }

    /**
     * get the prompt type of a tab position
     * @param position tab position
     * @return prompt type
     */
    public static PromptType getPositionToPromptType(int position) {
        return switch (position) {
            case 1 -> PromptType.P_CH01_OK;
            case 2 -> PromptType.P_CH02_OK;
            case 3 -> PromptType.P_BASE_NG;
            case 4 -> PromptType.P_CH01_NG;
            case 5 -> PromptType.P_CH02_NG;
            default -> PromptType.P_BASE_OK;
        };
    }


    /**
     * get item count
     * @return item count
     */
    @Override
    public int getItemCount() {
        return PromptType.values().length;
    }

    /**
     * get the prompt fragments which are currently alive.
     * Fragments restored by FragmentStateAdapter after recreation are not passed through
     * createFragment(), so they are looked up from the FragmentManager.
     * @return fragments
     */
    private List<PromptAbstractFragment> getPromptFragments() {
        List<PromptAbstractFragment> list = new ArrayList<>();
        for (Fragment fragment : fragmentManager.getFragments()) {
            if (fragment instanceof PromptAbstractFragment promptFragment) {
                list.add(promptFragment);
            }
        }
        return list;
    }

    /**
     * save the text of all live tabs into the application
     */
    public void actionSave() {
        for (PromptAbstractFragment fragment: getPromptFragments()) {
            fragment.onSave();
        }
    }

    /**
     * reload the text of all live tabs from the application
     */
    public void actionLoad() {
        for (PromptAbstractFragment fragment: getPromptFragments()) {
            fragment.onLoad();
        }
    }
}
