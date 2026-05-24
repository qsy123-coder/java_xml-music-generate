package com.example.wenxin;

import android.content.Context;
import android.net.Uri;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseSongRepository {

    private static final String COLLECTION_SONGS = "songs";

    private final boolean available;
    private final FirebaseAuth auth;
    private final FirebaseFirestore firestore;
    private final FirebaseStorage storage;

    public FirebaseSongRepository(Context context) {
        available = ensureFirebaseAvailable(context);
        auth = available ? FirebaseAuth.getInstance() : null;
        firestore = available ? FirebaseFirestore.getInstance() : null;
        storage = available ? FirebaseStorage.getInstance() : null;
    }

    public boolean isAvailable() {
        return available;
    }

    public Task<AuthResult> signInAnonymously() {
        if (!available) {
            return Tasks.forException(new IllegalStateException("Firebase 未配置"));
        }
        return auth.signInAnonymously();
    }

    public Task<AuthResult> signInWithEmail(String email, String password) {
        if (!available) {
            return Tasks.forException(new IllegalStateException("Firebase 未配置"));
        }
        return auth.signInWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> createUserWithEmail(String email, String password) {
        if (!available) {
            return Tasks.forException(new IllegalStateException("Firebase 未配置"));
        }
        return auth.createUserWithEmailAndPassword(email, password);
    }

    public void saveSongMetadata(Song song) {
        if (!available || song == null || song.getId() == null || song.getId().trim().isEmpty()) {
            return;
        }
        ensureSignedIn().addOnSuccessListener(result -> firestore.collection(COLLECTION_SONGS)
                .document(song.getId())
                .set(toMap(song)));
    }

    public Task<Uri> uploadAudioAndGetUrl(Song song, Uri localAudioUri) {
        if (!available) {
            return Tasks.forException(new IllegalStateException("Firebase 未配置"));
        }
        if (song == null || localAudioUri == null) {
            return Tasks.forException(new IllegalArgumentException("歌曲或音频文件为空"));
        }
        String path = "songs/" + safeId(song) + "/audio.mp3";
        StorageReference reference = storage.getReference().child(path);
        return reference.putFile(localAudioUri).continueWithTask(task -> {
            if (!task.isSuccessful()) {
                throw task.getException() == null ? new IllegalStateException("音频上传失败") : task.getException();
            }
            return reference.getDownloadUrl();
        });
    }

    private Task<AuthResult> ensureSignedIn() {
        if (auth.getCurrentUser() != null) {
            return Tasks.forResult((AuthResult) null);
        }
        return auth.signInAnonymously();
    }

    private static boolean ensureFirebaseAvailable(Context context) {
        try {
            List<FirebaseApp> apps = FirebaseApp.getApps(context.getApplicationContext());
            if (!apps.isEmpty()) {
                return true;
            }
            return FirebaseApp.initializeApp(context.getApplicationContext()) != null;
        } catch (IllegalStateException exception) {
            return false;
        }
    }

    private static Map<String, Object> toMap(Song song) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", song.getId());
        map.put("title", song.getTitle());
        map.put("authorOrStyle", song.getArtistOrStyle());
        map.put("style", song.getStyle());
        map.put("description", song.getDescription());
        map.put("lyrics", song.getLyrics());
        map.put("alignedLyrics", song.getAlignedLyrics());
        map.put("audioUrl", song.getAudioUrl());
        map.put("coverUrl", song.getCoverUrl());
        map.put("duration", song.getDuration());
        map.put("generatedAt", song.getGeneratedAt());
        return map;
    }

    private static String safeId(Song song) {
        String id = song.getId();
        return id == null || id.trim().isEmpty() ? String.valueOf(System.currentTimeMillis()) : id.replaceAll("[^a-zA-Z0-9_-]", "_");
    }
}
