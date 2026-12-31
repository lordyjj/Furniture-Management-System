package dlmworks.furnitask;

public record Item(Product product, int quantity) {
    // --- Getters ---
    public Product getProduct() { 
        return product; 
    }
    public int getQuantity() { 
        return quantity; 
    }

    // --- Price multiplied by quantity ---
    public long subtotal() {
        return product.cents() * quantity;
    }
}