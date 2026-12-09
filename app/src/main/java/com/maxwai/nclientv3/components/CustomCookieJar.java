package com.maxwai.nclientv3.components;

import androidx.annotation.NonNull;

import com.franmontiel.persistentcookiejar.ClearableCookieJar;
import com.franmontiel.persistentcookiejar.cache.CookieCache;
import com.franmontiel.persistentcookiejar.persistence.CookiePersistor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import okhttp3.Cookie;
import okhttp3.HttpUrl;

public class CustomCookieJar implements ClearableCookieJar {
    private final CookieCache cache;
    private final CookiePersistor persistor;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public CustomCookieJar(CookieCache cache, CookiePersistor persistor) {
        this.cache = cache;
        this.persistor = persistor;
        this.cache.addAll(persistor.loadAll());
    }

    private static List<Cookie> filterPersistentCookies(List<Cookie> cookies) {
        List<Cookie> persistentCookies = null;
        for (Cookie cookie : cookies) {
            if (cookie.persistent()) {
                if (persistentCookies == null) persistentCookies = new ArrayList<>(cookies.size());
                persistentCookies.add(cookie);
            }
        }
        return persistentCookies != null ? persistentCookies : Collections.emptyList();
    }

    private static boolean isCookieExpired(Cookie cookie, long now) {
        return cookie.expiresAt() < now;
    }

    @Override
    public void saveFromResponse(@NonNull HttpUrl url, @NonNull List<Cookie> cookies) {
        if (cookies.isEmpty()) return;
        List<Cookie> persistent = filterPersistentCookies(cookies);
        lock.writeLock().lock();
        try {
            cache.addAll(cookies);
            if (!persistent.isEmpty()) {
                persistor.saveAll(persistent);
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    @NonNull
    @Override
    public List<Cookie> loadForRequest(@NonNull HttpUrl url) {
        long now = System.currentTimeMillis();
        boolean hasExpired = false;
        List<Cookie> validCookies = null;

        lock.readLock().lock();
        try {
            for (Cookie currentCookie : cache) {
                if (isCookieExpired(currentCookie, now)) {
                    hasExpired = true;
                } else if (currentCookie.matches(url)) {
                    if (validCookies == null) validCookies = new ArrayList<>(4);
                    validCookies.add(currentCookie);
                }
            }
        } finally {
            lock.readLock().unlock();
        }

        if (hasExpired) {
            List<Cookie> cookiesToRemove = new ArrayList<>(4);
            lock.writeLock().lock();
            try {
                for (Iterator<Cookie> it = cache.iterator(); it.hasNext(); ) {
                    Cookie c = it.next();
                    if (isCookieExpired(c, now)) {
                        cookiesToRemove.add(c);
                        it.remove();
                    }
                }
                if (!cookiesToRemove.isEmpty()) {
                    persistor.removeAll(cookiesToRemove);
                }
            } finally {
                lock.writeLock().unlock();
            }
        }

        return validCookies != null ? validCookies : Collections.emptyList();
    }

    @Override
    public void clearSession() {
        lock.writeLock().lock();
        try {
            cache.clear();
            cache.addAll(persistor.loadAll());
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public void clear() {
        lock.writeLock().lock();
        try {
            cache.clear();
            persistor.clear();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void removeCookie(String name) {
        if (name == null) return;
        lock.writeLock().lock();
        try {
            List<Cookie> toRemove = new ArrayList<>(2);
            for (Iterator<Cookie> it = cache.iterator(); it.hasNext(); ) {
                Cookie cookie = it.next();
                if (name.equals(cookie.name())) {
                    toRemove.add(cookie);
                    it.remove();
                }
            }
            if (!toRemove.isEmpty()) {
                persistor.removeAll(toRemove);
            }
        } finally {
            lock.writeLock().unlock();
        }
    }
}
