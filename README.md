# NotifyLAN – LAN Notice & Notification System

Java Swing desktop app with a server (for the administrator) and a client (for the lab PCs).
It uses TCP sockets, finds the server automatically over the LAN, and saves history in MySQL.

## Folder structure

```
NotifyLAN/
├─ src/com/notifylan/
│  ├─ common/   Protocol.java  Notification.java  Priority.java  Theme.java
│  ├─ server/   ServerApp.java (main)  NotifyServer.java  ClientHandler.java
│  │            DiscoveryResponder.java  Database.java  ServerConfig.java  ServerListener.java
│  └─ client/   ClientApp.java (main)  ClientConnection.java  NotificationRenderer.java  HistoryDialog.java
├─ resources/com/notifylan/logo.png      window logo
├─ icons/        put YOUR NotifyLAN.ico here (NotifyLAN-generated.ico is a fallback)
├─ lib/          put mysql-connector-j.jar here
├─ database/notifylan.sql
├─ installer/    NotifyLAN-Server.iss  NotifyLAN-Client.iss   (Inno Setup -> setup .exe)
├─ build.bat  run-server.bat  run-client.bat  package.bat
```

## Step 1 – Requirements (one time)
1. JDK 17 or newer (you already have one if IntelliJ works). Check with `javac -version` and `jpackage --version`.
2. MySQL Server 8 + MySQL Workbench (you already use these).
3. MySQL Connector/J: download the "Platform Independent" ZIP from https://dev.mysql.com/downloads/connector/j/ ,
   take `mysql-connector-j-9.x.x.jar` out of it, **rename it to `mysql-connector-j.jar`**, and put it in `lib\`.
4. Copy your existing `NotifyLAN.ico` into `icons\`.
5. Inno Setup 6 (free): https://jrsoftware.org/isdl.php . This builds the setup .exe files, not MSI.

## Step 2 – Database
Open MySQL Workbench, connect as root, open `database\notifylan.sql` and run it (lightning icon).
This creates the `notifylan` database, the `notifications` table, and the user `notifylan` / `notifylan123`.
If you'd rather use root, open the server and use **DATABASE SETTINGS** to type your root password.
Settings are saved in `%USERPROFILE%\NotifyLAN\server.properties`.

## Step 3 – Build and test
```
cd path\to\NotifyLAN
build.bat
run-server.bat
run-client.bat      (run it 2–3 times to get several clients)
```
The server starts by itself. Each client asks for a name, finds the server, and shows **Connected**.

## Step 4 – Package the .exe apps
```
package.bat
```
This makes `dist\app-image\NotifyLAN-Server\NotifyLAN-Server.exe` and `dist\app-image\NotifyLAN-Client\NotifyLAN-Client.exe`
(the same layout as your old client: exe + app\ + runtime\).

## Step 5 – Make the setup installers (.exe)
Open `installer\NotifyLAN-Server.iss` in Inno Setup and press **Compile**. Then do the same for `NotifyLAN-Client.iss`.
Output: `dist\installers\NotifyLAN-Server-Setup.exe` and `NotifyLAN-Client-Setup.exe`.
The installers add Start-menu and desktop shortcuts and a Windows Firewall rule.

## Demo
* **Two PCs on the same Wi-Fi/LAN:** install the server on PC 1 and the client on PC 2. The client finds the server on its own.
  If the network blocks discovery, click **SERVER IP** on the client and type the IP shown at the bottom of the server window.
* **One PC:** run the server and 2 client instances (different names). This is allowed by the assignment.
* Show: online clients list → broadcast → private message (select a client) → HIGH/URGENT popup → VIEW HISTORY → MySQL table
  (`SELECT * FROM notifications;`).

## Java concepts used (for the viva)
OOP (classes, interface `ServerListener`, enum `Priority`), sockets (TCP `ServerSocket`/`Socket`, UDP `DatagramSocket` broadcast),
multithreading (thread per client via `ExecutorService`, background connection thread, `SwingUtilities.invokeLater`),
collections (`ConcurrentHashMap` of online clients, `List`, `DefaultListModel`), JDBC with `PreparedStatement`,
exception handling (connection failures, MySQL offline → in-memory fallback, auto-reconnect), file handling (`server.properties`),
serialization (`Notification implements Serializable`).

## Ports
TCP 5050 (messages), UDP 5051 (server discovery). If Windows shows a firewall prompt, tick **Private networks** and click **Allow**.
