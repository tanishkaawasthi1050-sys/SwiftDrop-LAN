import java.io.*;
import java.util.ArrayList;
import java.util.List;

// Saves and loads transfer history using serialization
public class History {
    private final File file;

    public History() {
        // Saved in C:\Users\<you>\AppData\Roaming\SwiftDrop\history.dat
        String base = System.getenv("APPDATA");
        if (base == null) base = System.getProperty("user.home");
        File folder = new File(base, "SwiftDrop");
        folder.mkdirs();
        file = new File(folder, "history.dat");
    }

    // Reads the saved list from the file (DESERIALIZATION)
    @SuppressWarnings("unchecked")
    public synchronized List<HistoryEntry> load() {
        if (!file.exists()) return new ArrayList<>();
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            return (List<HistoryEntry>) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            // File missing or damaged - start with an empty history
            return new ArrayList<>();
        }
    }

    // Adds one entry and saves. Reads the file first, so two copies
    // of the app on one laptop don't erase each other's entries.
    public synchronized void add(HistoryEntry entry) {
        List<HistoryEntry> list = load();
        list.add(0, entry);   // newest at the top
        save(list);
    }

    public synchronized void clear() {
        save(new ArrayList<>());
    }

    // Writes the list to the file (SERIALIZATION)
    private void save(List<HistoryEntry> list) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
            out.writeObject(new ArrayList<>(list));
        } catch (IOException e) {
            System.out.println("Could not save history: " + e.getMessage());
        }
    }
}