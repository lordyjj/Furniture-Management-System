package dlmworks.furnitask;

public enum Role {
    OWNER("Owner"),
    STAFF("Staff");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    // --- Getter ---
    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}