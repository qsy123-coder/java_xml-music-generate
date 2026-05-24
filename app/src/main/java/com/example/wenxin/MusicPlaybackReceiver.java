package com.example.wenxin;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class MusicPlaybackReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null) {
            MusicPlayerActivity.handlePlaybackAction(intent.getAction());
        }
    }
}
