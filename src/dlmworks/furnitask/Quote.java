package dlmworks.furnitask;

import java.time.LocalDateTime;

public record Quote(int id, String name, String phone, String item, String size,
                    String notes, LocalDateTime created, boolean handled) {
    // --- Getters ---
    public int getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getItem() { return item; }
    public String getSize() { return size; }
    public String getNotes() { return notes; }
    public LocalDateTime getCreated() { return created; }
    public boolean isHandled() { return handled; }
}