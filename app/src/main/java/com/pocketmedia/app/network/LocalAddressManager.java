package com.pocketmedia.app.network;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.List;

public class LocalAddressManager {

    public static String getLocalIpAddress(Context context) {
        String address = getUsableLanAddressOrNull(context);
        return address != null ? address : "127.0.0.1";
    }

    public static boolean hasUsableLanAddress(Context context) {
        return getUsableLanAddressOrNull(context) != null;
    }

    public static String getUsableLanAddressOrNull(Context context) {
        if (context == null) return null;
        Context appContext = context.getApplicationContext();

        try {
            // 1. Try ConnectivityManager LinkProperties (Android 10+)
            ConnectivityManager cm = (ConnectivityManager) appContext.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                Network activeNetwork = cm.getActiveNetwork();
                if (activeNetwork != null) {
                    LinkProperties lp = cm.getLinkProperties(activeNetwork);
                    if (lp != null) {
                        for (LinkAddress la : lp.getLinkAddresses()) {
                            InetAddress addr = la.getAddress();
                            if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && !addr.isLinkLocalAddress()) {
                                String host = addr.getHostAddress();
                                if (host != null && !host.startsWith("127.") && !"0.0.0.0".equals(host)) {
                                    return host;
                                }
                            }
                        }
                    }
                }
            }

            // 2. Try WifiManager
            WifiManager wifiManager = (WifiManager) appContext.getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null && wifiManager.isWifiEnabled()) {
                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                if (wifiInfo != null) {
                    int ipAddress = wifiInfo.getIpAddress();
                    if (ipAddress != 0) {
                        String ip = String.format("%d.%d.%d.%d",
                                (ipAddress & 0xff),
                                (ipAddress >> 8 & 0xff),
                                (ipAddress >> 16 & 0xff),
                                (ipAddress >> 24 & 0xff));
                        if (!"0.0.0.0".equals(ip) && !"127.0.0.1".equals(ip)) {
                            return ip;
                        }
                    }
                }
            }

            // 3. Fallback: NetworkInterface enumeration prioritizing wlan/eth/rndis
            List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
            for (NetworkInterface intf : interfaces) {
                if (!intf.isUp() || intf.isLoopback()) continue;
                String name = intf.getName().toLowerCase();
                if (name.contains("wlan") || name.contains("eth") || name.contains("rndis") || name.contains("ap") || name.contains("swlan")) {
                    List<InetAddress> addrs = Collections.list(intf.getInetAddresses());
                    for (InetAddress addr : addrs) {
                        if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && !addr.isLinkLocalAddress()) {
                            String sAddr = addr.getHostAddress();
                            if (sAddr != null && !sAddr.startsWith("127.") && !"0.0.0.0".equals(sAddr)) {
                                return sAddr;
                            }
                        }
                    }
                }
            }

            // Any non-loopback IPv4 interface fallback
            for (NetworkInterface intf : interfaces) {
                if (!intf.isUp() || intf.isLoopback()) continue;
                List<InetAddress> addrs = Collections.list(intf.getInetAddresses());
                for (InetAddress addr : addrs) {
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && !addr.isLinkLocalAddress()) {
                        String sAddr = addr.getHostAddress();
                        if (sAddr != null && !sAddr.startsWith("127.") && !"0.0.0.0".equals(sAddr)) {
                            return sAddr;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }
}
