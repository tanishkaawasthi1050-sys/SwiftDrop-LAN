import java.io.*;
import java.net.*;

// Sends and receives files over TCP
public class FileTransfer {
    private static final int BUFFER_SIZE = 8192;      // send files in 8 KB pieces
    private static final int CONNECT_TIMEOUT = 5000;  // give up connecting after 5 sec

    private final ServerSocket serverSocket;
    private final MainWindow window;
    private final String myName;

    public FileTransfer(ServerSocket serverSocket, MainWindow window, String myName) {
        this.serverSocket = serverSocket;
        this.window = window;
        this.myName = myName;
    }

    // ===================== RECEIVING =====================

    // Starts a background thread that waits for incoming files
    public void startReceiving() {
        Thread t = new Thread(this::acceptLoop, "Receiver");
        t.setDaemon(true);
        t.start();
    }

    // Waits for senders; each sender gets its own thread (multiple clients)
    private void acceptLoop() {
        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept();   // waits here for a sender
                Thread t = new Thread(() -> handleIncoming(socket), "Incoming-Transfer");
                t.setDaemon(true);
                t.start();
            } catch (IOException e) {
                // Temporary problem or app closing - keep waiting
            }
        }
    }

    // Handles one incoming file from start to end
    private void handleIncoming(Socket socket) {
        File target = null;
        boolean success = false;

        try (Socket s = socket;
             DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
             DataOutputStream out = new DataOutputStream(s.getOutputStream())) {

            // 1. Read the header: who is sending, file name, file size
            String senderName = in.readUTF();
            String fileName = new File(in.readUTF()).getName(); // keep only the name (safety)
            long size = in.readLong();

            // 2. Ask the user: accept or reject?
            boolean accepted = window.askToAccept(senderName, fileName, size);
            out.writeBoolean(accepted);
            out.flush();

            if (!accepted) {
                window.setStatus("Rejected " + fileName + " from " + senderName);
                window.addHistory("Rejected " + fileName + " from " + senderName);
                return;
            }

            // 3. Prepare the save location: Downloads\SwiftDrop
            File folder = new File(System.getProperty("user.home"),
                    "Downloads" + File.separator + "SwiftDrop");
            folder.mkdirs();
            target = uniqueFile(folder, fileName);

            // 4. Receive the file bytes
            window.setStatus("Receiving " + fileName + " from " + senderName + "...");
            try (FileOutputStream fileOut = new FileOutputStream(target)) {
                copy(in, fileOut, size);
            }

            // 5. Tell the sender everything arrived
            out.writeBoolean(true);
            out.flush();
            success = true;

            window.setStatus("Received " + fileName + " (saved in Downloads\\SwiftDrop)");
            window.addHistory("Received " + fileName + " from " + senderName);
            window.showInfo("File received and saved to:\n" + target.getAbsolutePath());

        } catch (IOException e) {
            window.setStatus("Receiving failed - the sender may have cancelled.");
            window.addHistory("FAILED to receive a file (connection lost)");
        } finally {
            // Delete a half-received file so no broken file is left behind
            if (!success && target != null) {
                target.delete();
            }
        }
    }

    // If photo.png already exists, save as photo (1).png, photo (2).png ...
    private File uniqueFile(File folder, String name) {
        File file = new File(folder, name);
        int dot = name.lastIndexOf('.');
        String base = (dot > 0) ? name.substring(0, dot) : name;
        String ext = (dot > 0) ? name.substring(dot) : "";
        int count = 1;
        while (file.exists()) {
            file = new File(folder, base + " (" + count + ")" + ext);
            count++;
        }
        return file;
    }

    // ===================== SENDING =====================

    // Sends one file to one device (MainWindow runs this in a background thread)
    public void sendFile(File file, Device device) {
        try (Socket socket = new Socket()) {
            // 1. Connect (give up after 5 seconds)
            socket.connect(new InetSocketAddress(device.getIp(), device.getPort()),
                    CONNECT_TIMEOUT);
            DataOutputStream out = new DataOutputStream(
                    new BufferedOutputStream(socket.getOutputStream()));
            DataInputStream in = new DataInputStream(socket.getInputStream());

            // 2. Send the header
            out.writeUTF(myName);
            out.writeUTF(file.getName());
            out.writeLong(file.length());
            out.flush();

            // 3. Wait for accept / reject
            window.setStatus("Waiting for " + device.getName() + " to accept...");
            boolean accepted = in.readBoolean();
            if (!accepted) {
                window.setStatus(device.getName() + " rejected the file");
                window.addHistory("Rejected by " + device.getName() + ": " + file.getName());
                window.showInfo(device.getName() + " rejected the file.");
                return;
            }

            // 4. Send the file bytes
            window.setStatus("Sending " + file.getName() + "...");
            try (FileInputStream fileIn = new FileInputStream(file)) {
                copy(fileIn, out, file.length());
            }

            // 5. Wait for "saved OK"
            in.readBoolean();
            window.setStatus("Sent " + file.getName() + " to " + device.getName());
            window.addHistory("Sent " + file.getName() + " to " + device.getName());
            window.showInfo("File sent successfully to " + device.getName() + ".");

        } catch (SocketTimeoutException e) {
            fail("Could not reach " + device.getName() + " (connection timed out).");
        } catch (ConnectException e) {
            fail("Could not connect to " + device.getName() + ". Is SwiftDrop still open there?");
        } catch (FileNotFoundException e) {
            fail("Could not open the file. It may have been moved or deleted.");
        } catch (IOException e) {
            fail("Sending failed - the other device may have closed the app.");
        }
    }

    private void fail(String message) {
        window.setStatus(message);
        window.addHistory("FAILED: " + message);
        window.updateProgress(0);
        window.showError(message);
    }

    // ===================== SHARED =====================

    // Copies exactly 'size' bytes in 8 KB pieces and updates the progress bar
    private void copy(InputStream in, OutputStream out, long size) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long done = 0;
        int lastPercent = -1;
        window.updateProgress(0);

        while (done < size) {
            int toRead = (int) Math.min(buffer.length, size - done);
            int read = in.read(buffer, 0, toRead);
            if (read == -1) {
                throw new IOException("Connection lost during transfer");
            }
            out.write(buffer, 0, read);
            done += read;

            int percent = (int) (done * 100 / size);
            if (percent != lastPercent) {          // update only when % changes
                window.updateProgress(percent);
                lastPercent = percent;
            }
        }
        out.flush();
        window.updateProgress(100);
    }
}