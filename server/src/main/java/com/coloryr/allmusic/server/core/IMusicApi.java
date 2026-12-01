package com.coloryr.allmusic.server.core;

import com.coloryr.allmusic.server.core.music.LyricSave;
import com.coloryr.allmusic.server.core.objs.music.SearchPageObj;
import com.coloryr.allmusic.server.core.objs.music.SongInfoObj;

import java.io.File;
import java.util.List;

public interface IMusicApi {
    void reload(File path);

    default void stop() {}

    String getId();

    SongInfoObj getMusic(String id, String player, boolean isList);

    /** 歌曲通过时长检查并进入播放队列后调用。 */
    default void onQueued(SongInfoObj song) {}

    SearchPageObj search(String[] args);

    void setList(String id, Object sender);

    LyricSave getLyric(String id);

    /** 音源可用这条消息告诉玩家本首跳过的具体原因。 */
    class PlayUnavailable extends RuntimeException {
        public PlayUnavailable(String message) { super(message); }
    }

    String getPlayUrl(String id);

    boolean isBusy();

    String getMusicId(String arg);

    boolean checkId(String id);

    void command(Object sender, String name, String[] args);

    List<String> tab(Object sender, String name, String[] args);
}
