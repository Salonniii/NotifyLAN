package com.notifylan.server;

import com.notifylan.common.Notification;
import com.notifylan.common.Priority;
import com.notifylan.common.Protocol;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** TCP server: accepts many clients, one thread per client, and delivers notifications. */
public class NotifyServer {

    private final Database database;
    private final ServerListener listener;
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();

    private ServerSocket serverSocket;
    private ExecutorService pool;
    private DiscoveryResponder discovery;
    private volatile boolean running;

    public NotifyServer(Database database, ServerListener listener) {
        this.database = database;
        this.listener = listener;
    }

    public synchronized void start() throws IOException {
        if (running) return;
        serverSocket = new ServerSocket(Protocol.TCP_PORT);
        pool = Executors.newCachedThreadPool();
        running = true;

        discovery = new DiscoveryResponder(listener);
        discovery.start();

        Thread acceptThread = new Thread(this::acceptLoop, "accept-loop");
        acceptThread.setDaemon(true);
        acceptThread.start();
        listener.onLog("Server started on TCP port " + Protocol.TCP_PORT
                + " (discovery UDP " + Protocol.DISCOVERY_PORT + ")");
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                pool.execute(new ClientHandler(socket, this));
            } catch (IOException e) {
                if (running) listener.onLog("Accept error: " + e.getMessage());
            }
        }
    }

    public synchronized void stop() {
        if (!running) return;
        running = false;
        for (ClientHandler c : clients.values()) c.close();
        clients.clear();
        try { serverSocket.close(); } catch (IOException ignored) { }
        if (discovery != null) discovery.shutdown();
        pool.shutdownNow();
        listener.onClientsChanged();
        listener.onLog("Server stopped");
    }

    public boolean isRunning() { return running; }

    /** Registers a client, making the name unique if it is already taken. */
    synchronized String register(String requestedName, ClientHandler handler) {
        String base = requestedName == null || requestedName.isBlank() ? "Client" : requestedName.trim();
        String name = base;
        int n = 2;
        while (clients.containsKey(name)) name = base + " (" + n++ + ")";
        clients.put(name, handler);
        handler.send(Protocol.build(Protocol.WELCOME, name));
        listener.onLog(name + " connected from " + handler.getAddress());
        listener.onClientsChanged();
        broadcastOnlineCount();
        return name;
    }

    void unregister(String name) {
        if (name != null && clients.remove(name) != null) {
            listener.onLog(name + " disconnected");
            listener.onClientsChanged();
            broadcastOnlineCount();
        }
    }

    private void broadcastOnlineCount() {
        String line = Protocol.build(Protocol.ONLINE, String.valueOf(clients.size()));
        for (ClientHandler c : clients.values()) c.send(line);
    }

    /** Sends a notification to every connected client. Returns number of receivers. */
    public int broadcast(String sender, Priority priority, String message) {
        Notification n = database.save(Notification.TYPE_BROADCAST, priority, sender, "ALL", message);
        String line = n.toLine(Protocol.NOTIFY);
        for (ClientHandler c : clients.values()) c.send(line);
        listener.onLog("[BROADCAST/" + priority + "] to " + clients.size() + " client(s): " + message);
        return clients.size();
    }

    /** Sends a private notification to one client. Returns false if client is offline. */
    public boolean sendPrivate(String sender, String clientName, Priority priority, String message) {
        ClientHandler target = clients.get(clientName);
        if (target == null) return false;
        Notification n = database.save(Notification.TYPE_PRIVATE, priority, sender, clientName, message);
        target.send(n.toLine(Protocol.NOTIFY));
        listener.onLog("[PRIVATE/" + priority + "] to " + clientName + ": " + message);
        return true;
    }

    public List<String> getOnlineClients() {
        List<String> list = new ArrayList<>();
        for (Map.Entry<String, ClientHandler> e : clients.entrySet()) {
            list.add(e.getKey() + "  -  " + e.getValue().getAddress());
        }
        list.sort(String::compareToIgnoreCase);
        return list;
    }

    Database getDatabase() { return database; }

    ServerListener getListener() { return listener; }
}
