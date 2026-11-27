package com.notifylan.common;

/**
 * Shared network protocol used by NotifyLAN server and client.
 *
 * TCP (port 5050): one command per line, fields separated by TAB.
 *   Client -> Server
 *     HELLO   name              register with a display name
 *     HISTORY                   ask for notification history
 *     BYE                       disconnect
 *   Server -> Client
 *     WELCOME name              registration accepted (name may be adjusted if duplicate)
 *     NOTIFY  id type priority sender time message
 *     HIST    id type priority sender time message
 *     HIST_END
 *     ONLINE  count             number of connected clients
 *     ERROR   text
 *
 * UDP (port 5051): server discovery on the LAN.
 *   Client broadcasts "NOTIFYLAN_DISCOVER", server answers "NOTIFYLAN_SERVER|5050".
 */
public final class Protocol {

    public static final int TCP_PORT = 5050;
    public static final int DISCOVERY_PORT = 5051;

    public static final String DISCOVER_REQUEST = "NOTIFYLAN_DISCOVER";
    public static final String DISCOVER_REPLY = "NOTIFYLAN_SERVER";

    public static final String HELLO = "HELLO";
    public static final String HISTORY = "HISTORY";
    public static final String BYE = "BYE";

    public static final String WELCOME = "WELCOME";
    public static final String NOTIFY = "NOTIFY";
    public static final String HIST = "HIST";
    public static final String HIST_END = "HIST_END";
    public static final String ONLINE = "ONLINE";
    public static final String ERROR = "ERROR";

    private Protocol() { }

    /** Joins fields into a single protocol line (escaping tabs/newlines). */
    public static String build(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append('\t');
            sb.append(escape(fields[i] == null ? "" : fields[i]));
        }
        return sb.toString();
    }

    /** Splits a protocol line back into its fields. */
    public static String[] parse(String line) {
        String[] parts = line.split("\t", -1);
        for (int i = 0; i < parts.length; i++) parts[i] = unescape(parts[i]);
        return parts;
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "");
    }

    private static String unescape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                if (n == 't') sb.append('\t');
                else if (n == 'n') sb.append('\n');
                else sb.append(n);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
