import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

// Finds other SwiftDrop apps on the same network using UDP messages
public class Discovery {
    private static final String PREFIX = "SWIFTDROP";   // marks our app's messages
    private static final int BASE_PORT = 50505;          // first mailbox port
    private static final int PORT_COUNT = 10;            // ports 50505 to 50514
    private static final int ANNOUNCE_EVERY_MS = 2000;   // shout every 2 seconds
    private static final int FORGET_AFTER_MS = 7000;     // remove if silent 7 seconds

    private final String myId = UUID.randomUUID().toString();
    private final String myName;
    private final int myTcpPort;
    private final MainWindow window;

    private final Map<String, Device> devices = new HashMap<>();
    private DatagramSocket listenSocket;
    private DatagramSocket sendSocket;

    public Discovery(MainWindow window, int myTcpPort) {
        this.window = window;
        this.myTcpPort = myTcpPort;
        this.myName = getComputerName();
    }

    public String getMyName() { return myName; }

    // Opens the sockets and starts two background threads
    public void start() throws SocketException {
        listenSocket = openListenSocket();
        sendSocket = new DatagramSocket();
        sendSocket.setBroadcast(true);

        Thread listener = new Thread(this::listenLoop, "Discovery-Listener");
        listener.setDaemon(true);   // thread stops when the app closes
        listener.start();

        Thread announcer = new Thread(this::announceLoop, "Discovery-Announcer");
        announcer.setDaemon(true);
        announcer.start();
    }

    // Takes the first free mailbox port, so two copies on one laptop both work
    private DatagramSocket openListenSocket() throws SocketException {
        for (int port = BASE_PORT; port < BASE_PORT + PORT_COUNT; port++) {
            try {
                return new DatagramSocket(port);
            } catch (SocketException e) {
                // Port is busy (another copy uses it) - try the next one
            }
        }
        throw new SocketException("No free discovery port between "
                + BASE_PORT + " and " + (BASE_PORT + PORT_COUNT - 1));
    }

    // THREAD 1: shouts "I'm here" every 2 seconds to all mailbox ports
    private void announceLoop() {
        String message = PREFIX + "|" + myId + "|" + myName + "|" + myTcpPort;
        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        while (true) {
            for (InetAddress target : getTargets()) {
                for (int port = BASE_PORT; port < BASE_PORT + PORT_COUNT; port++) {
                    try {
                        sendSocket.send(new DatagramPacket(data, data.length, target, port));
                    } catch (Exception e) {
                        // One address failed (e.g. adapter off) - keep going
                    }
                }
            }
            removeOldDevices();
            try {
                Thread.sleep(ANNOUNCE_EVERY_MS);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    // Where to send the shout: whole network + this same computer
    private List<InetAddress> getTargets() {
        List<InetAddress> targets = new ArrayList<>();
        try {
            targets.add(InetAddress.getByName("255.255.255.255")); // everyone on LAN
            targets.add(InetAddress.getByName("127.0.0.1"));       // copies on this laptop
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                    if (ia.getBroadcast() != null) {
                        targets.add(ia.getBroadcast());   // e.g. 192.168.1.255
                    }
                }
            }
        } catch (Exception e) {
            // If listing adapters fails, we still have the first two targets
        }
        return targets;
    }

    // THREAD 2: waits for shouts from other apps
    private void listenLoop() {
        byte[] buffer = new byte[512];
        while (true) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                listenSocket.receive(packet);   // waits here until a message arrives
                String text = new String(packet.getData(), 0, packet.getLength(),
                        StandardCharsets.UTF_8);
                handleMessage(text, packet.getAddress().getHostAddress());
            } catch (Exception e) {
                if (listenSocket.isClosed()) return;
            }
        }
    }

    // Reads a message like: SWIFTDROP|id|LAPTOP-NAME|50600
    private void handleMessage(String text, String senderIp) {
        String[] parts = text.split("\\|");
        if (parts.length != 4 || !parts[0].equals(PREFIX)) return; // not our app
        String id = parts[1];
        if (id.equals(myId)) return;                                // our own shout

        int port;
        try {
            port = Integer.parseInt(parts[3]);
        } catch (NumberFormatException e) {
            return;                                                 // broken message
        }

        synchronized (devices) {
            Device device = devices.get(id);
            if (device == null) {
                devices.put(id, new Device(id, parts[2], senderIp, port));
                updateWindow();                                     // new device found
            } else {
                device.setLastSeen(System.currentTimeMillis());     // still alive
            }
        }
    }

    // Removes devices we haven't heard from for 7 seconds
    private void removeOldDevices() {
        long now = System.currentTimeMillis();
        synchronized (devices) {
            boolean removed = devices.values()
                    .removeIf(d -> now - d.getLastSeen() > FORGET_AFTER_MS);
            if (removed) updateWindow();
        }
    }

    private void updateWindow() {
        window.showDevices(new ArrayList<>(devices.values()));
    }

    private String getComputerName() {
        String name = System.getenv("COMPUTERNAME");
        if (name != null && !name.isEmpty()) return name;
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "Unknown-PC";
        }
    }
}