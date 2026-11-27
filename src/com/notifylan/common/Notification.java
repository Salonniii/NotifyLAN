package com.notifylan.common;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** One notification sent by the administrator. */
public class Notification implements Serializable {

    private static final long serialVersionUID = 1L;
    public static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    public static final String TYPE_BROADCAST = "BROADCAST";
    public static final String TYPE_PRIVATE = "PRIVATE";

    private final long id;
    private final String type;       // BROADCAST or PRIVATE
    private final Priority priority;
    private final String sender;
    private final String recipient;  // "ALL" for broadcast, client name for private
    private final String message;
    private final LocalDateTime sentAt;

    public Notification(long id, String type, Priority priority, String sender,
                        String recipient, String message, LocalDateTime sentAt) {
        this.id = id;
        this.type = type;
        this.priority = priority;
        this.sender = sender;
        this.recipient = recipient;
        this.message = message;
        this.sentAt = sentAt;
    }

    public long getId() { return id; }
    public String getType() { return type; }
    public Priority getPriority() { return priority; }
    public String getSender() { return sender; }
    public String getRecipient() { return recipient; }
    public String getMessage() { return message; }
    public LocalDateTime getSentAt() { return sentAt; }
    public String getTimeText() { return sentAt.format(TIME_FORMAT); }

    public boolean isPrivate() { return TYPE_PRIVATE.equals(type); }

    /** Converts to a protocol line with the given command (NOTIFY or HIST). */
    public String toLine(String command) {
        return Protocol.build(command, String.valueOf(id), type, priority.name(),
                sender, getTimeText(), message);
    }

    /** Builds a Notification from a NOTIFY/HIST line received by the client. */
    public static Notification fromFields(String[] f) {
        LocalDateTime time;
        try {
            time = LocalDateTime.parse(f[5], TIME_FORMAT);
        } catch (Exception e) {
            time = LocalDateTime.now();
        }
        long id;
        try {
            id = Long.parseLong(f[1]);
        } catch (NumberFormatException e) {
            id = 0;
        }
        return new Notification(id, f[2], Priority.fromString(f[3]), f[4], "", f[6], time);
    }
}
