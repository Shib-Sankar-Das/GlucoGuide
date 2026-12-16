package com.faltenreich.diaguard.shared.networking;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collections;

public class HttpClientTest {

    @Test
    public void ipv4IsTriedFirstAndTheOrderIsKeptOtherwise() throws UnknownHostException {
        InetAddress first6 = InetAddress.getByName("2001:db8::1");
        InetAddress second6 = InetAddress.getByName("2001:db8::2");
        InetAddress first4 = InetAddress.getByName("192.0.2.1");
        InetAddress second4 = InetAddress.getByName("192.0.2.2");
        assertEquals(
            Arrays.asList(first4, second4, first6, second6),
            HttpClient.preferIpv4(Arrays.asList(first6, first4, second6, second4))
        );
    }

    @Test
    public void networksWithoutIpv4StillWork() throws UnknownHostException {
        InetAddress only6 = InetAddress.getByName("2001:db8::1");
        assertEquals(Collections.singletonList(only6), HttpClient.preferIpv4(Collections.singletonList(only6)));
    }
}
