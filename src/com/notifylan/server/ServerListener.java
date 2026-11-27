package com.notifylan.server;

/** Callbacks from the network layer to the GUI. */
public interface ServerListener {
    void onLog(String message);
    void onClientsChanged();
}
