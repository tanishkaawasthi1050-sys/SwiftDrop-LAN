import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.net.ServerSocket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MainWindow extends JFrame {

    // Screen parts we need to use in more than one place
    private DefaultListModel<Device> deviceListModel = new DefaultListModel<>();
    private JList<Device> deviceList = new JList<>(deviceListModel);
    private JLabel subtitleLabel = new JLabel("Share files with computers on your network");
    private JLabel fileLabel = new JLabel("No file selected");
    private JButton sendButton = new JButton("Send");
    private JProgressBar progressBar = new JProgressBar(0, 100);
    private JLabel statusLabel = new JLabel("Starting...");
    private DefaultListModel<String> historyModel = new DefaultListModel<>();
    private File selectedFile = null;

    // Network parts
    private ServerSocket serverSocket;   // receives files
    private Discovery discovery;         // finds other devices
    private FileTransfer fileTransfer;   // sends and receives files
    private History history = new History();   // saves history to a file

    public MainWindow() {
        setTitle("SwiftDrop");
        setSize(700, 480);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Send", createSendPanel());
        tabs.addTab("History", createHistoryPanel());

        statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        add(createHeader(), BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        // Load saved history from the file
        for (HistoryEntry entry : history.load()) {
            historyModel.addElement(entry.toString());
        }

        startNetwork();
    }

    // Opens the receiving port, starts discovery and file receiving
    private void startNetwork() {
        try {
            serverSocket = new ServerSocket(0);   // 0 = Windows picks a free port
            int myPort = serverSocket.getLocalPort();

            discovery = new Discovery(this, myPort);
            discovery.start();

            fileTransfer = new FileTransfer(serverSocket, this, discovery.getMyName());
            fileTransfer.startReceiving();

            subtitleLabel.setText("This device: " + discovery.getMyName()
                    + "   |   Receiving on port " + myPort);
            statusLabel.setText("Searching for devices...");
        } catch (IOException e) {
            statusLabel.setText("Network error: " + e.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Could not start network features.\n" + e.getMessage(),
                    "Network error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Called by Discovery (from a background thread) when the device list changes
    public void showDevices(List<Device> devices) {
        SwingUtilities.invokeLater(() -> {
            Device selected = deviceList.getSelectedValue();   // remember selection
            deviceListModel.clear();
            for (Device d : devices) {
                deviceListModel.addElement(d);
            }
            if (selected != null) {
                deviceList.setSelectedValue(selected, false);  // keep it selected
            }
            statusLabel.setText(devices.isEmpty()
                    ? "No devices found yet - searching..."
                    : devices.size() + " device(s) found");
        });
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(new Color(33, 97, 140));
        header.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel title = new JLabel("SwiftDrop");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(Color.WHITE);

        subtitleLabel.setForeground(new Color(220, 235, 245));

        // Title and subtitle stacked on the right of the logo
        JPanel texts = new JPanel(new BorderLayout());
        texts.setOpaque(false);
        texts.add(title, BorderLayout.NORTH);
        texts.add(subtitleLabel, BorderLayout.SOUTH);

        // Logo on the left (only if logo.png exists)
        java.net.URL iconUrl = getClass().getResource("/logo.png");
        if (iconUrl != null) {
            Image small = new ImageIcon(iconUrl).getImage()
                    .getScaledInstance(48, 48, Image.SCALE_SMOOTH);
            header.add(new JLabel(new ImageIcon(small)), BorderLayout.WEST);
        }

        header.add(texts, BorderLayout.CENTER);
        return header;
    }

    private JPanel createSendPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // LEFT: list of nearby devices
        deviceList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane deviceScroll = new JScrollPane(deviceList);
        deviceScroll.setBorder(BorderFactory.createTitledBorder("Nearby devices"));
        deviceScroll.setPreferredSize(new Dimension(250, 0));

        // RIGHT: buttons, file name and progress bar
        JButton chooseButton = new JButton("Choose File...");
        progressBar.setStringPainted(true);

        chooseButton.addActionListener(e -> chooseFile());
        sendButton.addActionListener(e -> sendFile());

        JPanel controls = new JPanel(new GridLayout(4, 1, 0, 10));
        controls.add(chooseButton);
        controls.add(fileLabel);
        controls.add(sendButton);
        controls.add(progressBar);

        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Send a file"));
        right.add(controls, BorderLayout.NORTH);

        panel.add(deviceScroll, BorderLayout.WEST);
        panel.add(right, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JList<String> historyList = new JList<>(historyModel);
        panel.add(new JScrollPane(historyList), BorderLayout.CENTER);

        JButton clearButton = new JButton("Clear History");
        clearButton.addActionListener(e -> clearHistory());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(clearButton);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private void clearHistory() {
        int answer = JOptionPane.showConfirmDialog(this, "Delete all transfer history?",
                "Clear History", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            history.clear();
            historyModel.clear();
        }
    }

    private void chooseFile() {
        JFileChooser chooser = new JFileChooser();
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            selectedFile = chooser.getSelectedFile();
            fileLabel.setText("Selected: " + selectedFile.getName()
                    + " (" + selectedFile.length() / 1024 + " KB)");
            statusLabel.setText("File ready to send");
        }
    }

    private void sendFile() {
        if (selectedFile == null) {
            JOptionPane.showMessageDialog(this, "Please choose a file first.",
                    "No file", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!selectedFile.exists()) {
            JOptionPane.showMessageDialog(this, "The selected file no longer exists.",
                    "File missing", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Device device = deviceList.getSelectedValue();
        if (device == null) {
            JOptionPane.showMessageDialog(this, "Please select a device to send to.",
                    "No device", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (fileTransfer == null) {
            JOptionPane.showMessageDialog(this, "Network is not running, so files can't be sent.",
                    "Network error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        File file = selectedFile;
        sendButton.setEnabled(false);   // stop double-clicking during a transfer
        progressBar.setValue(0);

        // Send in a background thread so the window doesn't freeze
        Thread sender = new Thread(() -> {
            fileTransfer.sendFile(file, device);
            SwingUtilities.invokeLater(() -> sendButton.setEnabled(true));
        }, "Sender");
        sender.setDaemon(true);
        sender.start();
    }

    // ===== Methods FileTransfer calls from background threads =====

    public void setStatus(String text) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(text));
    }

    public void updateProgress(int percent) {
        SwingUtilities.invokeLater(() -> progressBar.setValue(percent));
    }

    public void addHistory(String text) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
        HistoryEntry entry = new HistoryEntry(time, text);
        history.add(entry);   // save to the file
        SwingUtilities.invokeLater(() -> historyModel.add(0, entry.toString()));
    }

    public void showInfo(String message) {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, message,
                "SwiftDrop", JOptionPane.INFORMATION_MESSAGE));
    }

    public void showError(String message) {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, message,
                "SwiftDrop - Error", JOptionPane.ERROR_MESSAGE));
    }

    // Shows the Accept/Reject popup and WAITS for the user's answer
    public boolean askToAccept(String sender, String fileName, long size) {
        final int[] answer = new int[1];
        try {
            SwingUtilities.invokeAndWait(() -> answer[0] = JOptionPane.showConfirmDialog(this,
                    sender + " wants to send you:\n\n" + fileName
                            + "  (" + size / 1024 + " KB)\n\nAccept this file?",
                    "Incoming file", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE));
        } catch (Exception e) {
            return false;   // if the popup fails, treat it as "reject"
        }
        return answer[0] == JOptionPane.YES_OPTION;
    }
}