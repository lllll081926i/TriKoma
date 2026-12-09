package com.maxwai.nclientv3.utility.network;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.maxwai.nclientv3.utility.LogUtility;

public class NetworkUtil {
    private volatile static ConnectionType type = ConnectionType.WIFI;

    public static ConnectionType getType() {
        return type;
    }

    public static void setType(ConnectionType x) {
        if (type != x) {
            LogUtility.d("new Status: " + x);
            type = x;
        }
    }

    private static ConnectionType resolveType(@NonNull ConnectivityManager cm, @Nullable Network network) {
        if (network == null) return ConnectionType.WIFI;
        NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
        return resolveTypeFromCapabilities(capabilities);
    }

    private static ConnectionType resolveTypeFromCapabilities(@Nullable NetworkCapabilities capabilities) {
        if (capabilities == null) {
            return ConnectionType.WIFI;
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return ConnectionType.WIFI;
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            return ConnectionType.CELLULAR;
        }
        return ConnectionType.WIFI;
    }

    public static void initConnectivity(@NonNull Context context) {
        context = context.getApplicationContext();
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return;

        ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                setType(resolveType(cm, network));
            }

            @Override
            public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities networkCapabilities) {
                setType(resolveTypeFromCapabilities(networkCapabilities));
            }

            @Override
            public void onLost(@NonNull Network network) {
                setType(resolveType(cm, cm.getActiveNetwork()));
            }
        };
        try {
            cm.registerDefaultNetworkCallback(callback);
            setType(resolveType(cm, cm.getActiveNetwork()));
        } catch (SecurityException e) {
            LogUtility.e("Problem initializing connectivity", e);
        }
    }

    public enum ConnectionType {WIFI, CELLULAR}

}
