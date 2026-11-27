package com.notifylan.server;

import com.notifylan.common.Notification;
import com.notifylan.common.Protocol;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Handles one connected client on its own thread. */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final NotifyServer server;
    private PrintWriter out;
    private String name;

    public ClientHandler(Socket socket, NotifyServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            String line;
            while ((line = in.readLine()) != null) {
                String[] f = Protocol.parse(line);
                switch (f[0]) {
                    case Protocol.HELLO:
                        if (name == null) {
                            name = server.register(f.length > 1 ? f[1] : "", this);  // also sends WELCOME
                        }
                        break;
                    case Protocol.HISTORY:
                        sendHistory();
                        break;
                    case Protocol.BYE:
                        return;
                    default:
                        send(Protocol.build(Protocol.ERROR, "Unknown command: " + f[0]));
                }
            }
        } catch (IOException e) {
            // connection lost - normal when a client closes
        } finally {
            server.unregister(name);
            close();
        }
    }

    private void sendHistory() {
        if (name == null) return;
        List<Notification> history = server.getDatabase().historyFor(name, 100);
        for (Notification n : history) send(n.toLine(Protocol.HIST));
        send(Protocol.HIST_END);
    }

    /** Thread-safe send (called from GUI thread for broadcasts). */
    public synchronized void send(String line) {
        if (out != null) out.println(line);
    }

    public String getAddress() {
        return socket.getInetAddress().getHostAddress();
    }

    public void close() {
        try { socket.close(); } catch (IOException ignored) { }
    }
}
