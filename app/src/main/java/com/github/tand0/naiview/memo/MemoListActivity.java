package com.github.tand0.naiview.memo;

import com.github.tand0.naiview.R;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.Collator;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/** (D) メモ一覧の画面 */
public class MemoListActivity extends BaseActivity {
    /** 並び順を保存するときの名前 */
    private static final String STATE_SORT = "sort";

    /** 一覧の並び順。ソートボタンのポップアップメニューに、この順に並ぶ */
    private enum Sort {
        /** 作成昇順 (最初の並び順) */
        CREATED_ASC(R.string.memo_sort_created_asc),
        /** 作成降順 */
        CREATED_DESC(R.string.memo_sort_created_desc),
        /** 更新昇順 */
        UPDATED_ASC(R.string.memo_sort_updated_asc),
        /** 更新降順 */
        UPDATED_DESC(R.string.memo_sort_updated_desc),
        /** タイトル昇順 */
        TITLE_ASC(R.string.memo_sort_title_asc),
        /** タイトル降順 */
        TITLE_DESC(R.string.memo_sort_title_desc);

        /** ポップアップメニューに出す並び順の名前 */
        @StringRes
        final int label;

        Sort(@StringRes int label) {
            this.label = label;
        }

        /**
         * この並び順で比べる部品
         * @return 比べる部品 (同じ値なら ID で比べる)
         */
        Comparator<Memo> comparator() {
            Comparator<Memo> base;
            switch (this) {
                case CREATED_ASC:
                case CREATED_DESC:
                    base = Comparator.comparingLong(memo -> memo.createdAt);
                    break;
                case UPDATED_ASC:
                case UPDATED_DESC:
                    base = Comparator.comparingLong(memo -> memo.updatedAt);
                    break;
                default:
                    Collator collator = Collator.getInstance();
                    base = Comparator.comparing(Memo::getTitle, collator);
                    break;
            }
            Comparator<Memo> result = base.thenComparingLong(memo -> memo.id);
            return isDescending() ? result.reversed() : result;
        }

        /**
         * 降順か
         * @return 降順なら true
         */
        private boolean isDescending() {
            return this == CREATED_DESC || this == UPDATED_DESC || this == TITLE_DESC;
        }
    }

    /** 表示中のメモの一覧 (内容は先頭だけ) */
    private final List<Memo> memos = new ArrayList<>();
    /** メモの一覧を RecyclerView に渡す部品 */
    private final MemoAdapter adapter = new MemoAdapter();
    /** メモが1件も無いときに出す案内 */
    private View emptyView;
    /** 今の並び順 */
    private Sort sort = Sort.CREATED_ASC;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentLayout(R.layout.activity_memo_list);
        emptyView = findViewById(R.id.empty);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        findViewById(R.id.button_add).setOnClickListener(v -> openMemo(Memo.NO_ID));
        findViewById(R.id.button_sort).setOnClickListener(this::showSortMenu);
        setupToolbar();
        if (savedInstanceState == null) {
            log(R.string.log_open_memo_list);
        } else {
            String name = savedInstanceState.getString(STATE_SORT);
            if (name != null) {
                sort = Sort.valueOf(name);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SORT, sort.name());
    }

    /** メモ帳から戻ってきたときにも、一覧を読み直す */
    @Override
    protected void onResume() {
        super.onResume();
        memos.clear();
        memos.addAll(getMainApplication().getMemoDatabase().list());
        sortMemos();
        emptyView.setVisibility(memos.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /**
     * 並び順を選ぶポップアップメニューを出す。今の並び順に印を付ける
     * @param anchor メニューを出す位置の部品 (ソートボタン)
     */
    private void showSortMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        Menu menu = popup.getMenu();
        for (Sort item : Sort.values()) {
            menu.add(Menu.NONE, item.ordinal(), item.ordinal(), item.label)
                    .setChecked(item == sort);
        }
        menu.setGroupCheckable(Menu.NONE, true, true);
        popup.setOnMenuItemClickListener(item -> {
            sort = Sort.values()[item.getItemId()];
            sortMemos();
            return true;
        });
        popup.show();
    }

    /** 今の並び順で一覧を並べ替えて、表示し直す */
    private void sortMemos() {
        memos.sort(sort.comparator());
        adapter.notifyDataSetChanged();
    }

    private void openMemo(long id) {
        startActivity(new Intent(this, MemoActivity.class).putExtra(MemoActivity.EXTRA_ID, id));
    }

    /** 一覧の1件分の表示部品 */
    private static class MemoHolder extends RecyclerView.ViewHolder {
        /** 1行目: メモのタイトル */
        final TextView title;
        /** 2行目: 変更時刻と作成時刻 */
        final TextView date;

        MemoHolder(View view) {
            super(view);
            title = view.findViewById(R.id.title);
            date = view.findViewById(R.id.date);
        }
    }

    /** メモの一覧を RecyclerView に渡す */
    private class MemoAdapter extends RecyclerView.Adapter<MemoHolder> {
        @NonNull
        @Override
        public MemoHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new MemoHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_memo, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull MemoHolder holder, int position) {
            Memo memo = memos.get(position);
            String title = memo.getTitle();
            holder.title.setText(title.isEmpty() ? getString(R.string.memo_no_title) : title);
            DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
            holder.date.setText(getString(R.string.memo_dates,
                    format.format(new Date(memo.updatedAt)),
                    format.format(new Date(memo.createdAt))));
            holder.itemView.setOnClickListener(v -> openMemo(memo.id));
        }

        @Override
        public int getItemCount() {
            return memos.size();
        }
    }
}
