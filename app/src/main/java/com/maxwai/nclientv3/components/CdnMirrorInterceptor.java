package com.maxwai.nclientv3.components;

import androidx.annotation.NonNull;

import com.maxwai.nclientv3.utility.LogUtility;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Automatic CDN mirror failover for nhentai image/thumbnail hosts (i1..i4, t1..t4).
 * Remembers the last healthy mirror index per pool so transient 429/5xx/timeouts
 * seamlessly route to healthy edge mirrors without repeated stall latency.
 */
public final class CdnMirrorInterceptor implements Interceptor {
    private static final String[] IMAGE_MIRRORS = {"i1", "i2", "i3", "i4"};
    private static final String[] THUMB_MIRRORS = {"t1", "t2", "t3", "t4"};

    private static final AtomicInteger preferredImageMirror = new AtomicInteger(0);
    private static final AtomicInteger preferredThumbMirror = new AtomicInteger(0);

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        HttpUrl url = original.url();
        String host = url.host();

        int dot = host.indexOf('.');
        if (dot != 2) {
            return chain.proceed(original);
        }
        String sub = host.substring(0, 2);
        String baseDomain = host.substring(2); // includes leading '.'

        String[] mirrors;
        AtomicInteger preferred;
        if (sub.charAt(0) == 'i' && sub.charAt(1) >= '1' && sub.charAt(1) <= '9') {
            mirrors = IMAGE_MIRRORS;
            preferred = preferredImageMirror;
        } else if (sub.charAt(0) == 't' && sub.charAt(1) >= '1' && sub.charAt(1) <= '9') {
            mirrors = THUMB_MIRRORS;
            preferred = preferredThumbMirror;
        } else {
            return chain.proceed(original);
        }

        int startIdx = preferred.get() % mirrors.length;
        IOException lastException = null;
        Response lastResponse = null;

        for (int attempt = 0; attempt < mirrors.length; attempt++) {
            int idx = (startIdx + attempt) % mirrors.length;
            String candidateHost = mirrors[idx] + baseDomain;
            Request req = candidateHost.equals(host)
                ? original
                : original.newBuilder().url(url.newBuilder().host(candidateHost).build()).build();

            try {
                if (chain.call().isCanceled()) {
                    if (lastResponse != null) lastResponse.close();
                    throw new IOException("Canceled");
                }
                Response response = chain.proceed(req);
                int code = response.code();
                if (response.isSuccessful() || (code >= 300 && code < 400) || code == 404) {
                    if (idx != preferred.get()) {
                        preferred.set(idx);
                    }
                    if (lastResponse != null) lastResponse.close();
                    return response;
                }
                // Retryable CDN error (429 / 5xx / 403)
                if (code == 429 || code >= 500 || code == 403) {
                    if (lastResponse != null) lastResponse.close();
                    lastResponse = response;
                    continue;
                }
                if (lastResponse != null) lastResponse.close();
                return response;
            } catch (IOException e) {
                if (chain.call().isCanceled()) {
                    if (lastResponse != null) lastResponse.close();
                    throw e;
                }
                lastException = e;
                LogUtility.d("CDN mirror " + candidateHost + " failed, trying next mirror");
            }
        }

        if (lastResponse != null) return lastResponse;
        throw lastException != null ? lastException : new IOException("All CDN mirrors failed for " + url);
    }
}
