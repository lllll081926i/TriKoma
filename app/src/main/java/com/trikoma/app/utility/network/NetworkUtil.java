package com.trikoma.app.utility.network;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.trikoma.app.utility.LogUtility;
import kotlinx.coroutines.flow.MutableStateFlow;
import kotlinx.coroutines.flow.StateFlow;
import kotlinx.coroutines.flow.StateFlowKt;

public class NetworkUtil {
    private static final MutableStateFlow<ConnectionType> type = StateFlowKt.MutableStateFlow(ConnectionType.UNKNOWN);

    public static StateFlow<ConnectionType> connectionType() {
        return type;
    }

    public static ConnectionType getType() {
        return type.getValue();
    }

    public static void setType(ConnectionType x) {
        if (type.getValue() != x) {
            LogUtility.d("new Status: " + x);
            type.setValue(x);
        }
    }

    private static ConnectionType resolveTypeFromCapabilities(@Nullable NetworkCapabilities capabilities) {
        if (capabilities == null) {
            return ConnectionType.UNKNOWN;
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return ConnectionType.CELLULAR;
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return ConnectionType.WIFI;
        }
        return ConnectionType.UNKNOWN;
    }

    public static void initConnectivity(@NonNull Context context) {
        context = context.getApplicationContext();
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return;

        ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
            private Network active;

            @Override
            public void onAvailable(@NonNull Network network) {
                active = network;
                setType(ConnectionType.UNKNOWN);
            }

            @Override
            public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities networkCapabilities) {
                if (network.equals(active)) setType(resolveTypeFromCapabilities(networkCapabilities));
            }

            @Override
            public void onLost(@NonNull Network network) {
                if (network.equals(active)) {
                    active = null;
                    setType(ConnectionType.UNKNOWN);
                }
            }
        };
        try {
            cm.registerDefaultNetworkCallback(callback);
        } catch (SecurityException e) {
            LogUtility.e("Problem initializing connectivity", e);
        }
    }

    public enum ConnectionType {WIFI, CELLULAR, UNKNOWN}

}
