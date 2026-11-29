// One device (another computer running SwiftDrop) that we found on the network
public class Device {
    private final String id;     // unique ID of that app copy
    private final String name;   // computer name, e.g. LAPTOP-UTKAR
    private final String ip;     // its network address
    private final int port;      // port where it receives files (Phase 4)
    private long lastSeen;       // last time we heard from it (milliseconds)

    public Device(String id, String name, String ip, int port) {
        this.id = id;
        this.name = name;
        this.ip = ip;
        this.port = port;
        this.lastSeen = System.currentTimeMillis();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getIp() { return ip; }
    public int getPort() { return port; }
    public long getLastSeen() { return lastSeen; }

    public void setLastSeen(long time) { lastSeen = time; }

    // This text is what appears in the "Nearby devices" list
    @Override
    public String toString() {
        return name + " (" + ip + ")";
    }
}