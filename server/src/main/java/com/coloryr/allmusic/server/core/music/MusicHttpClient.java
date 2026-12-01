package com.coloryr.allmusic.server.core.music;

import com.coloryr.allmusic.server.core.AllMusic;
import com.coloryr.allmusic.server.core.objs.CookieObj;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.cookie.BasicCookieStore;
import org.apache.hc.client5.http.cookie.Cookie;
import org.apache.hc.client5.http.cookie.CookieStore;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.cookie.BasicClientCookie;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.util.Timeout;

import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.time.Instant;
import java.util.List;

public class MusicHttpClient {
    public static final String UserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/145.0.0.0 Safari/537.36 Edg/145.0.0.0";
    private static final int CONNECT_TIMEOUT = 5;
    private static final int READ_TIMEOUT = 7;
    public static CloseableHttpClient client;

    public static void init() {
        try {
            RequestConfig requestConfig = RequestConfig.custom()
                    .setConnectTimeout(Timeout.ofSeconds(CONNECT_TIMEOUT))
                    .setResponseTimeout(Timeout.ofSeconds(READ_TIMEOUT))
                    .build();
            client = HttpClients.custom()
                    .setDefaultRequestConfig(requestConfig)
                    .build();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static BasicCookieStore current = new BasicCookieStore();
    private static Path cookiePath;
    private static String savedJson;

    public static synchronized CookieStore createCookieStore() {
        return current;
    }

    public static synchronized void loadCookies(Path path) throws IOException {
        List<CookieObj> entries;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            entries = AllMusic.gson.fromJson(reader, new TypeToken<List<CookieObj>>() {}.getType());
        }
        restore(entries == null ? new ArrayList<>() : entries);
        cookiePath = path;
        savedJson = entries == null ? null : AllMusic.gson.toJson(snapshot());
        if (entries == null) saveCookies(current);
    }

    private static void restore(List<CookieObj> entries) {
        BasicCookieStore store = new BasicCookieStore();
        for (CookieObj entry : entries) {
            BasicClientCookie cookie = new BasicClientCookie(entry.name, entry.value);
            String domain = entry.domain.startsWith(".") ? entry.domain.substring(1) : entry.domain;
            cookie.setDomain(domain);
            if (!entry.hostOnly) cookie.setAttribute("domain", domain);
            cookie.setPath(entry.path == null ? "/" : entry.path);
            cookie.setHttpOnly(entry.httpOnly);
            cookie.setSecure(entry.secure);
            if (entry.expirationDate != null) {
                cookie.setExpiryDate(Instant.ofEpochMilli(Math.round(entry.expirationDate * 1000)));
            }
            store.addCookie(cookie);
        }
        current = store;
        AllMusic.cookie = entries;
    }

    private static List<CookieObj> snapshot() {
        List<CookieObj> entries = new ArrayList<>();
        current.clearExpired(Instant.now());
        for (Cookie cookie : current.getCookies()) {
            CookieObj obj = new CookieObj();
            obj.name = cookie.getName();
            obj.value = cookie.getValue();
            obj.domain = cookie.getDomain();
            obj.hostOnly = !cookie.containsAttribute("domain");
            obj.path = cookie.getPath();
            obj.httpOnly = cookie.isHttpOnly();
            obj.secure = cookie.isSecure();
            Instant expiry = cookie.getExpiryInstant();
            if (expiry != null) obj.expirationDate = expiry.toEpochMilli() / 1000.0;
            entries.add(obj);
        }
        return entries;
    }

    // 保留旧 API 显式修改 AllMusic.cookie 后保存的用法。
    public static synchronized void replaceCookies(List<CookieObj> entries) {
        restore(entries);
        saveCookies(current);
    }

    public static void saveCookies(CookieStore store) {
        persistCookies(store);
    }

    public static synchronized boolean persistCookies(CookieStore store) {
        if (store != current) return false; // 这次请求属于 reload 前的会话
        List<CookieObj> entries = snapshot();
        String json = AllMusic.gson.toJson(entries);
        if (json.equals(savedJson)) return true;
        AllMusic.cookie = entries;
        try {
            Path temp = Files.createTempFile(cookiePath.toAbsolutePath().getParent(), "cookie-", ".tmp");
            try {
                Files.write(temp, json.getBytes(StandardCharsets.UTF_8));
                Files.move(temp, cookiePath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
            savedJson = json;
            return true;
        } catch (IOException e) {
            AllMusic.log.data("<light_purple>[AllMusic]<red>保存 cookie.json 失败：" + e.getMessage());
            return false;
        }
    }

    public static InputStream get(String path) {
        try {
            HttpGet request = new HttpGet(path);
            request.setHeader("user-agent", UserAgent);
            HttpClientContext context = HttpClientContext.create();
            CookieStore cookieStore = createCookieStore();
            context.setCookieStore(cookieStore);
            CloseableHttpResponse response = client.execute(request, context);
            saveCookies(cookieStore);
            int httpCode = response.getCode();
            HttpEntity entity = response.getEntity();
            if (entity == null) {
                response.close();
                AllMusic.log.data("<light_purple>[AllMusic]<red>获取网页错误");
                return null;
            }
            InputStream inputStream = entity.getContent();
            boolean ok = httpCode == 200;
            if (!ok) {
                EntityUtils.consume(entity);
                inputStream.close();
                response.close();
                return null;
            }
            // 注意：需要调用者关闭 InputStream
            return inputStream;
        } catch (Exception e) {
            AllMusic.log.data("<light_purple>[AllMusic]<red>获取网页错误");
            e.printStackTrace();
        }
        return null;
    }
}
