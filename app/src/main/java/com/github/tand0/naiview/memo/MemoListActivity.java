package com.github.tand0.naiview.memo;

import com.github.tand0.naiview.R;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** (D) メモ一覧の画面 */
public class MemoListActivity extends BaseActivity {
    private final List<Memo> memos = new ArrayList<>();
    private final MemoAdapter adapter = new MemoAdapter();
    private View emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentLayout(R.layout.activity_memo_list);
        emptyView = findViewById(R.id.empty);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        findViewById(R.id.button_add).setOnClickListener(v -> openMemo(Memo.NO_ID));
        findViewById(R.id.button_back).setOnClickListener(v -> finish());
        if (savedInstanceState == null) {
            log(R.string.log_open_memo_list);
        }
    }

    /** メモ帳から戻ってきたときにも、一覧を読み直す */
    @Override
    protected void onResume() {
        super.onResume();
        memos.clear();
        memos.addAll(getMainApplication().getMemoDatabase().list());
        adapter.notifyDataSetChanged();
        emptyView.setVisibility(memos.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openMemo(long id) {
        startActivity(new Intent(this, MemoActivity.class).putExtra(MemoActivity.EXTRA_ID, id));
    }

    /** 一覧の1件分の表示部品 */
    private static class MemoHolder extends RecyclerView.ViewHolder {
        final TextView title;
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
            holder.date.setText(getString(R.string.memo_updated_at,
                    format.format(new Date(memo.updatedAt))));
            holder.itemView.setOnClickListener(v -> openMemo(memo.id));
        }

        @Override
        public int getItemCount() {
            return memos.size();
        }
    }
}
