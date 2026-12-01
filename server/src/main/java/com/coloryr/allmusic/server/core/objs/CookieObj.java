package com.coloryr.allmusic.server.core.objs;

public class CookieObj {
    public String domain;
    public boolean hostOnly;
    public boolean httpOnly;
    public boolean secure;
    public Double expirationDate; // Cookie-Editor 使用 Unix 秒，允许小数
    public String name;
    public String path;
    public String value;
}

