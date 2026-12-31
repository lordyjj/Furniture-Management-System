package dlmworks.furnitask;

public record Account(String username, String name, Role role) {
    // --- Getters ---
    public String getUsername() { 
        return username; 
    }
    public String getName() { 
        return name; 
    }
    public Role getRole() { 
        return role; 
    }

    // --- True when this account has owner privileges ---
    public boolean owner() {
        return role == Role.OWNER;
    }
}