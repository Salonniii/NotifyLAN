package com.notifylan.server;

import com.notifylan.common.Protocol;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

/** Answers UDP broadcast "who is the NotifyLAN server?" requests from clients. */
public class DiscoveryResponder extends Thread {

    private final ServerListener listener;
    private DatagramSocket socket;
    private volatile boolean running = true;

    public DiscoveryResponder(ServerListener listener) {
        super("discovery-responder");
        this.listener = listener;
        setDaemon(true);
    }

    @Override
    public void run() {
        try {
            socket = new DatagramSocket(Protocol.DISCOVERY_PORT);
            socket.setBroadcast(true);
            byte[] buf = new byte[256];
            while (running) {
                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                socket.receive(packet);
                String msg = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8).trim();
                if (Protocol.DISCOVER_REQUEST.equals(msg)) {
                    byte[] reply = (Protocol.DISCOVER_REPLY + "|" + Protocol.TCP_PORT).getBytes(StandardCharsets.UTF_8);
                    socket.send(new DatagramPacket(reply, reply.length, packet.getAddress(), packet.getPort()));
                }
            }
        } catch (SocketException e) {
            if (running) listener.onLog("Discovery disabled: " + e.getMessage());
        } catch (Exception e) {
            if (running) listener.onLog("Discovery error: " + e.getMessage());
        }
    }

    public void shutdown() {
        running = false;
        if (socket != null) socket.close();
    }
}
