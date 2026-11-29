import java.io.Serializable;

// One line of transfer history. "Serializable" means it can be saved to a file.
public class HistoryEntry implements Serializable {
    private static final long serialVersionUID = 1L;   // version number of this class

    private final String time;
    private final String text;

    public HistoryEntry(String time, String text) {
        this.time = time;
        this.text = text;
    }

    @Override
    public String toString() {
        return "[" + time + "]  " + text;
    }
}