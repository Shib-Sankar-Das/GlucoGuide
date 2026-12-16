package com.faltenreich.diaguard.shared.networking;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Dispatcher;
import okhttp3.Dns;
import okhttp3.OkHttpClient;

/** Connections and the knowledge about unreachable addresses are shared by the whole app. */
public final class HttpClient {

    private static final OkHttpClient SHARED = new OkHttpClient.Builder()
        .dns(host -> preferIpv4(Dns.SYSTEM.lookup(host)))
        .build();

    private HttpClient() {
    }

    /** Requests of the returned client can be cancelled without cancelling those of other screens. */
    public static OkHttpClient withTimeout(int seconds) {
        return SHARED.newBuilder()
            .dispatcher(new Dispatcher())
            .callTimeout(seconds, TimeUnit.SECONDS)
            .build();
    }

    /** Some networks announce IPv6 without forwarding it. Each of these addresses would cost ten seconds. */
    static List<InetAddress> preferIpv4(List<InetAddress> addresses) {
        List<InetAddress> sorted = new ArrayList<>(addresses);
        Collections.sort(sorted, (one, two) -> Boolean.compare(one instanceof Inet6Address, two instanceof Inet6Address));
        return sorted;
    }
}
