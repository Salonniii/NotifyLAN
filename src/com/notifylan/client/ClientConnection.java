package com.notifylan.client;

import com.notifylan.common.Notification;
import com.notifylan.common.Protocol;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Finds the server on the LAN (UDP broadcast), connects over TCP and keeps the
 * connection alive - reconnecting automatically if the server restarts.
 */
public class ClientConnection extends Thread {

    public interface Listener {
        void onStatus(boolean connected, String text);
        void onNotification(Notification n);
        void onHistory(List<Notification> history);
        void onOnlineCount(int count);
    }

    private final String requestedName;
    private final Listener listener;
    private volatile String manualHost;      // set when user types an IP
    private volatile boolean running = true;
    private volatile Socket socket;
    private volatile PrintWriter out;
    private volatile String name;

    public ClientConnection(String requestedName, Listener listener) {
        super("client-connection");
        this.requestedName = requestedName;
        this.listener = listener;
        setDaemon(true);
    }

    public void setManualHost(String host) {
        this.manualHost = (host == null || host.isBlank()) ? null : host.trim();
        closeSocket();   // reconnect using the new host
    }

    public String getClientName() { return name == null ? requestedName : name; }

    @Override
    public void run() {
        while (running) {
            String host = manualHost != null ? manualHost : discoverServer();
            if (host == null) {
                listener.onStatus(false, "Server not found");
                sleepQuietly(3000);
                continue;
            }
            listener.onStatus(false, "Connecting to " + host + "...");
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress(host, Protocol.TCP_PORT), 4000);
                socket = s;
                out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                send(Protocol.build(Protocol.HELLO, requestedName));
                readLoop(in, host);
            } catch (IOException e) {
                // fall through to retry
            } finally {
                out = null;
                socket = null;
            }
            if (running) {
                listener.onStatus(false, manualHost != null ? "Server not found" : "Disconnected - retrying");
                sleepQuietly(2000);
            }
        }
    }

    private void readLoop(BufferedReader in, String host) throws IOException {
        List<Notification> history = new ArrayList<>();
        String line;
        while ((line = in.readLine()) != null) {
            String[] f = Protocol.parse(line);
            switch (f[0]) {
                case Protocol.WELCOME:
                    name = f[1];
                    listener.onStatus(true, "Connected to " + host);
                    break;
                case Protocol.NOTIFY:
                    if (f.length >= 7) listener.onNotification(Notification.fromFields(f));
                    break;
                case Protocol.HIST:
                    if (f.length >= 7) history.add(Notification.fromFields(f));
                    break;
                case Protocol.HIST_END:
                    listener.onHistory(new ArrayList<>(history));
                    history.clear();
                    break;
                case Protocol.ONLINE:
                    try { listener.onOnlineCount(Integer.parseInt(f[1])); } catch (Exception ignored) { }
                    break;
                default:
                    break;
            }
        }
    }

    /** Broadcasts a discovery packet and waits for the server's reply. */
    private String discoverServer() {
        try (DatagramSocket ds = new DatagramSocket()) {
            ds.setBroadcast(true);
            ds.setSoTimeout(1500);
            byte[] data = Protocol.DISCOVER_REQUEST.getBytes(StandardCharsets.UTF_8);
            for (InetAddress addr : broadcastAddresses()) {
                try {
                    ds.send(new DatagramPacket(data, data.length, addr, Protocol.DISCOVERY_PORT));
                } catch (IOException ignored) { }
            }
            byte[] buf = new byte[256];
            DatagramPacket reply = new DatagramPacket(buf, buf.length);
            ds.receive(reply);
            String msg = new String(reply.getData(), 0, reply.getLength(), StandardCharsets.UTF_8);
            if (msg.startsWith(Protocol.DISCOVER_REPLY)) return reply.getAddress().getHostAddress();
        } catch (IOException e) {
            // timeout = no server found
        }
        return null;
    }

    private static List<InetAddress> broadcastAddresses() {
        List<InetAddress> list = new ArrayList<>();
        try {
            list.add(InetAddress.getByName("255.255.255.255"));
            list.add(InetAddress.getLoopbackAddress());   // server on the same PC
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                    if (ia.getBroadcast() != null) list.add(ia.getBroadcast());
                }
            }
        } catch (Exception ignored) { }
        return list;
    }

    public boolean requestHistory() {
        return send(Protocol.HISTORY);
    }

    private boolean send(String line) {
        PrintWriter w = out;
        if (w == null) return false;
        synchronized (this) { w.println(line); }
        return true;
    }

    public void shutdown() {
        running = false;
        send(Protocol.BYE);
        closeSocket();
    }

    private void closeSocket() {
        Socket s = socket;
        if (s != null) {
            try { s.close(); } catch (IOException ignored) { }
        }
    }

    private static void sleepQuietly(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) { }
    }
}
