package dlmworks.furnitask;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public final class Report {
    public record Row(String name, int units, long sales) {}

    private final List<Order> all;
    private final List<Order> completed;

    public Report(Collection<Order> orders) {
        this.all = List.copyOf(orders);
        this.completed = all.stream().filter(Order::completed).toList();
    }

    // --- Getters ---
    public List<Order> getAll() { return all; }
    public List<Order> getCompleted() { return completed; }

    // --- Total sales of completed orders in date range ---
    public long salesFrom(LocalDate from, LocalDate to) {
        return completed.stream()
                .filter(o -> !o.created().toLocalDate().isBefore(from) && !o.created().toLocalDate().isAfter(to))
                .mapToLong(Order::total).sum();
    }

    // --- Number of completed orders in date range ---
    public int ordersFrom(LocalDate from, LocalDate to) {
        return (int) completed.stream()
                .filter(o -> !o.created().toLocalDate().isBefore(from) && !o.created().toLocalDate().isAfter(to))
                .count();
    }

    // --- Best-selling items ranked by units sold ---
    public List<Row> bestSellers(LocalDate from, LocalDate to, int limit) {
        Map<String, int[]> units = new LinkedHashMap<>();
        Map<String, long[]> sales = new LinkedHashMap<>();
        Map<String, String> names = new HashMap<>();
        for (Order o : completed) {
            LocalDate d = o.created().toLocalDate();
            if (d.isBefore(from) || d.isAfter(to)) continue;
            for (Item item : o.items()) {
                String id = item.product().id();
                names.put(id, item.product().name());
                units.computeIfAbsent(id, k -> new int[1])[0] += item.quantity();
                sales.computeIfAbsent(id, k -> new long[1])[0] += item.subtotal();
            }
        }
        return units.keySet().stream()
                .map(id -> new Row(names.get(id), units.get(id)[0], sales.get(id)[0]))
                .sorted(Comparator.comparingInt(Row::units).reversed().thenComparing(Row::name))
                .limit(limit).toList();
    }

    // --- Total unpaid balance across all orders ---
    public long outstandingBalance() {
        return all.stream().mapToLong(Order::balance).sum();
    }

    // --- Builds a CSV string that opens cleanly in Excel ---
    public static String csv(List<Order> orders) {
        DateTimeFormatter when = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        StringBuilder out = new StringBuilder();
        out.append("Order,Date,Customer,Phone,Address,Payment method,Status,Items,Delivery fee,Total,Paid,Balance\r\n");
        for (Order o : orders) {
            String items = o.items().stream()
                    .map(i -> i.quantity() + " x " + i.product().name())
                    .collect(Collectors.joining("; "));
            out.append(String.join(",",
                    cell(o.id()), cell(o.created().format(when)), cell(o.delivery().name()),
                    cell(o.delivery().phone()), cell(o.delivery().address()), cell(o.payment()),
                    cell(o.status().label()), cell(items),
                    pesos(o.fee()), pesos(o.total()), pesos(o.paid()), pesos(o.balance())))
                    .append("\r\n");
        }
        return out.toString();
    }

    private static String pesos(long cents) {
        return BigDecimal.valueOf(cents, 2).toPlainString();
    }

    private static String cell(String text) {
        String v = text == null ? "" : text;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) v = "'" + v;
        return '"' + v.replace("\"", "\"\"") + '"';
    }
}