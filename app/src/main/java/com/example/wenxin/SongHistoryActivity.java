package com.example.wenxin;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class SongHistoryActivity extends AppCompatActivity {

    private static final String TAG = "SongHistoryActivity";

    public static final String EXTRA_SELECTED_SONG_JSON = "extra_selected_song_json";

    private SongHistoryRepository repository;
    private SongHistoryAdapter adapter;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_song_history);

        repository = new SongHistoryRepository(this);
        tvEmpty = findViewById(R.id.tvHistoryEmpty);
        RecyclerView recyclerView = findViewById(R.id.recyclerHistorySongs);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SongHistoryAdapter(new SongHistoryAdapter.Listener() {
            @Override
            public void onClick(Song song) {
                Log.d(TAG, "history item clicked, songId=" + (song == null ? "null" : song.getId()) + ", title=" + (song == null ? "null" : song.getTitle()));
                new NowPlayingSongStore(SongHistoryActivity.this).save(song);
                MusicPlayerActivity.start(SongHistoryActivity.this, song);
            }

            @Override
            public void onDelete(Song song) {
                confirmDelete(song);
            }
        });
        recyclerView.setAdapter(adapter);

        findViewById(R.id.btnHistoryBack).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshSongs();
    }

    private void refreshSongs() {
        List<Song> songs = repository.getSongs();
        adapter.submitList(songs);
        tvEmpty.setVisibility(songs.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmDelete(Song song) {
        if (song == null) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("删除历史歌曲")
                .setMessage("确定删除《" + song.getTitle() + "》吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> {
                    repository.deleteSong(song.getId());
                    refreshSongs();
                })
                .show();
    }

    private static final class SongHistoryAdapter extends RecyclerView.Adapter<SongHistoryViewHolder> {

        interface Listener {
            void onClick(Song song);
            void onDelete(Song song);
        }

        private final Listener listener;
        private final List<Song> items = new ArrayList<>();

        SongHistoryAdapter(Listener listener) {
            this.listener = listener;
        }

        void submitList(List<Song> songs) {
            items.clear();
            if (songs != null) {
                items.addAll(songs);
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public SongHistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_song_history, parent, false);
            return new SongHistoryViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull SongHistoryViewHolder holder, int position) {
            holder.bind(items.get(position), listener);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private static final class SongHistoryViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvTitle;
        private final TextView tvStyle;
        private final TextView tvTime;
        private final TextView tvDesc;
        private final TextView btnDelete;

        SongHistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvHistoryTitle);
            tvStyle = itemView.findViewById(R.id.tvHistoryStyle);
            tvTime = itemView.findViewById(R.id.tvHistoryTime);
            tvDesc = itemView.findViewById(R.id.tvHistoryDesc);
            btnDelete = itemView.findViewById(R.id.btnDeleteHistorySong);
        }

        void bind(Song song, SongHistoryAdapter.Listener listener) {
            tvTitle.setText(song.getTitle());
            tvStyle.setText(song.getArtistOrStyle());
            tvTime.setText(SongHistoryLogic.formatGeneratedAt(song.getGeneratedAt()));
            tvDesc.setText(song.getDescription());
            itemView.setOnClickListener(v -> listener.onClick(song));
            btnDelete.setOnClickListener(v -> listener.onDelete(song));
        }
    }
}
