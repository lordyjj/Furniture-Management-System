package dlmworks.furnitask;

/** The steps an order goes through, in order. */
public enum Status {
    PENDING("Pending"),
    PREPARING("Preparing"),
    OUT_FOR_DELIVERY("Out for delivery"),
    COMPLETED("Completed");

    private final String label;

    Status(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** The next step, or null when the order is already completed. */
    public Status next() {
        return this == COMPLETED ? null : values()[ordinal() + 1];
    }

    @Override public String toString() {
        return label;
    }
}
