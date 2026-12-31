package dlmworks.furnitask;

public record Delivery(String name, String phone, String address) {
    // --- Getters ---
    public String getName() { 
        return name; 
    }
    public String getPhone() { 
        return phone; 
    }
    public String getAddress() { 
        return address; 
    }
}