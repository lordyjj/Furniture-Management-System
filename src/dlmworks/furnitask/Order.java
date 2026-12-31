package dlmworks.furnitask;

import java.time.LocalDateTime;
import java.util.List;

public record Order(String id, Delivery delivery, String payment, List<Item> items,
                    long fee, long paid, Status status, LocalDateTime created) {
    public Order {
        items = List.copyOf(items);
    }

    // --- Getters ---
    public String getId() { return id; }
    public Delivery getDelivery() { return delivery; }
    public String getPayment() { return payment; }
    public List<Item> getItems() { return items; }
    public long getFee() { return fee; }
    public long getPaid() { return paid; }
    public Status getStatus() { return status; }
    public LocalDateTime getCreated() { return created; }

    // --- Sum of all item subtotals ---
    public long subtotal() {
        return items.stream().mapToLong(Item::subtotal).sum();
    }

    // --- Grand total (items + delivery fee) ---
    public long total() {
        return subtotal() + fee;
    }

    // --- Remaining unpaid balance ---
    public long balance() {
        return Math.max(0, total() - paid);
    }

    public boolean completed() {
        return status == Status.COMPLETED;
    }

    // --- Required 50% down payment when installment is chosen ---
    public long downPayment() {
        return ShopInfo.PAY_DOWN.equals(payment) ? (total() + 1) / 2 : 0;
    }

    // --- Readable payment status badge text ---
    public String paymentStatus() {
        if (paid <= 0) return "Unpaid";
        return balance() == 0 ? "Paid in full" : "Partly paid";
    }

    public Order withStatus(Status s) {
        return new Order(id, delivery, payment, items, fee, paid, s, created);
    }

    public Order withPaid(long amount) {
        return new Order(id, delivery, payment, items, fee, amount, status, created);
    }
}