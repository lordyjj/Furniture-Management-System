package dlmworks.furnitask;

import java.awt.image.BufferedImage;

public record Product(String id, String name, String category, String material, String size,
                      String description, long cents, int stock, BufferedImage photo) {

    // --- Getters ---
    public String getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getMaterial() { return material; }
    public String getSize() { return size; }
    public String getDescription() { return description; }
    public long getCents() { return cents; }
    public int getStock() { return stock; }
    public BufferedImage getPhoto() { return photo; }

    // --- Returns a copy with updated stock ---
    public Product withStock(int units) {
        return new Product(id, name, category, material, size, description, cents, units, photo);
    }

    // --- Returns a copy with updated photo ---
    public Product withPhoto(BufferedImage image) {
        return new Product(id, name, category, material, size, description, cents, stock, image);
    }

    // --- Stock status helpers ---
    public boolean soldOut() {
        return stock <= 0;
    }

    public boolean lowStock() {
        return stock > 0 && stock <= ShopInfo.LOW_STOCK;
    }
}