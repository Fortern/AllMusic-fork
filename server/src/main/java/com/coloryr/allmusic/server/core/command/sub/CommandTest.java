package com.coloryr.allmusic.server.core.command.sub;

import com.coloryr.allmusic.server.core.AllMusic;
import com.coloryr.allmusic.server.core.IMusicApi;
import com.coloryr.allmusic.server.core.command.ACommand;
import com.coloryr.allmusic.server.core.objs.music.SongInfoObj;

import java.util.concurrent.CompletableFuture;

public class CommandTest extends ACommand {
    @Override
    public void execute(Object sender, String name, String[] args) {
        if (args.length < 2 || args.length > 3) {
            AllMusic.side.sendMessage(sender, AllMusic.getMessage().command.error);
            return;
        }
        String musicID = args[args.length - 1];
        String apiID = args.length == 3 ? args[1] : AllMusic.getConfig().defaultApi;
        IMusicApi api = AllMusic.MUSIC_APIS.get(apiID);
        if (api == null) {
            AllMusic.side.sendMessage(sender, AllMusic.getMessage().musicPlay.error2);
            return;
        }

        if (api.checkId(musicID)) {
            AllMusic.side.sendMessage(sender, "<light_purple>[AllMusic]<dark_green>正在测试解析" + musicID);
            CompletableFuture.runAsync(() -> test(sender, api, musicID));
        }
    }

    private void test(Object sender, IMusicApi api, String musicID) {
        try {
            SongInfoObj info = api.getMusic(musicID, "test", false);
            if (info == null) {
                AllMusic.side.sendMessageTask(sender, "<light_purple>[AllMusic]<dark_green>测试解析失败");
                return;
            }
            AllMusic.side.sendMessageTask(sender, "<light_purple>[AllMusic]<dark_green>音乐名称 " + info.getName());
            AllMusic.side.sendMessageTask(sender, "<light_purple>[AllMusic]<dark_green>音乐作者 " + info.getAuthor());
            String url = api.getPlayUrl(musicID);
            AllMusic.side.sendMessageTask(sender, "<light_purple>[AllMusic]<dark_green>播放地址 " + url);
        } catch (IMusicApi.PlayUnavailable e) {
            AllMusic.side.sendMessageTask(sender, "[AllMusic] " + e.getMessage());
        } catch (Exception e) {
            AllMusic.side.sendMessageTask(sender, "<light_purple>[AllMusic]<dark_green>测试解析错误");
            e.printStackTrace();
        }
    }
}
