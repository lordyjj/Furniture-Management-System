package dlmworks.ui;

import dlmworks.furnitask.Money;
import dlmworks.furnitask.Product;
import dlmworks.furnitask.ShopInfo;
import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

final class CatalogScreen {
    private static final String[] SORTS = {
        "Furniture ID", "Stock: low to high", "Stock: high to low",
        "Price: low to high", "Price: high to low", "Name: A to Z"
    };
    private static final String ALL = "All";

    private final FurniTrackUI ui;
    private final boolean admin;
    private String search = "";
    private String category = ALL;
    private int sortIndex = 0;

    CatalogScreen(FurniTrackUI ui, boolean admin) {
        this.ui = ui;
        this.admin = admin;
    }

    // --- Getters and Setters ---
    public String getSearch() { return search; }
    public void setSearch(String search) { this.search = search == null ? "" : search; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category == null ? ALL : category; }

    public int getSortIndex() { return sortIndex; }
    public void setSortIndex(int sortIndex) { this.sortIndex = sortIndex; }

    void reset() {
        setSearch("");
        setCategory(ALL);
        setSortIndex(0);
    }

    void clearSearch() {
        setSearch("");
    }

    // --- Filters and sorts products based on current search, category, and sort ---
    private List<Product> matches() {
        Comparator<Product> byId = Comparator.comparing(Product::id);
        Comparator<Product> order = switch (sortIndex) {
            case 1 -> Comparator.comparingInt(Product::stock).thenComparing(byId);
            case 2 -> Comparator.comparingInt(Product::stock).reversed().thenComparing(byId);
            case 3 -> Comparator.comparingLong(Product::cents).thenComparing(byId);
            case 4 -> Comparator.comparingLong(Product::cents).reversed().thenComparing(byId);
            case 5 -> Comparator.comparing((Product x) -> x.name().toLowerCase(Locale.ROOT)).thenComparing(byId);
            default -> byId;
        };
        String key = getSearch().strip().toLowerCase(Locale.ROOT);
        return ui.store.products().stream()
                .filter(p -> category.equals(ALL) || p.category().equals(category))
                .filter(p -> (p.id() + " " + p.name() + " " + p.category() + " " + p.material() + " " + p.size())
                        .toLowerCase(Locale.ROOT).contains(key))
                .sorted(order).toList();
    }

    // --- Renders the catalog screen ---
    void show() {
        Page p = ui.page(
                admin ? "ADMIN / INVENTORY" : "SHOP FURNITURE",
                admin ? "Furniture Inventory" : "Furniture Catalog",
                admin ? "Welcome, " + ui.getAccount().name() + "!"
                        : "Quality furniture and glass aluminum from " + ShopInfo.NAME + ".",
                admin ? null : ui.shop::welcome);

        // --- Rounded search input ---
        JTextField query = Ui.field(p.body(), admin ? "Search inventory" : "Search furniture", getSearch());
        query.setHorizontalAlignment(SwingConstants.LEFT);

        // --- Slideable horizontal category bar ---
        List<String> categories = new ArrayList<>(ui.store.categories());
        if (!category.equals(ALL) && !categories.contains(category)) setCategory(ALL);
        categories.add(0, ALL);

        JPanel sliderTrack = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        sliderTrack.setOpaque(false);
        for (String c : categories) {
            JButton chip = Ui.button(c, c.equals(getCategory()), Glyph.NONE, () -> {
                setSearch(query.getText());
                setCategory(c);
                show();
            });
            sliderTrack.add(chip);
        }

        JScrollPane categorySlider = new JScrollPane(sliderTrack,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        categorySlider.setBorder(new EmptyBorder(0, 0, 4, 0));
        categorySlider.setOpaque(false);
        categorySlider.getViewport().setOpaque(false);
        categorySlider.getHorizontalScrollBar().setUnitIncrement(18);
        categorySlider.setPreferredSize(new Dimension(0, 56));
        categorySlider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        p.add(Ui.label("CATEGORIES (SWIPE / SCROLL →)", 11, Theme.MUTED, true));
        p.add(categorySlider);

        // --- Clear and Sort buttons ---
        JPanel tools = new JPanel(new GridLayout(1, 2, 8, 0));
        tools.setOpaque(false);
        tools.add(Ui.button("Clear", false, () -> {
            reset();
            show();
        }));
        tools.add(Ui.button("Sort", false, this::sortScreen));
        p.add(tools);

        // --- Product results grid ---
        JPanel results = Ui.stack();
        p.add(results);
        Runnable refresh = () -> {
            setSearch(query.getText());
            results.removeAll();
            List<Product> products = matches();
            Ui.add(results, Ui.label(products.size() + (products.size() == 1 ? " item found" : " items found"),
                    12, Theme.INK, true));
            if (products.isEmpty()) {
                Ui.add(results, Ui.wrap(ui.store.products().isEmpty()
                        ? "No furniture has been added yet."
                        : "No matching furniture. Try another search or tap Clear."));
            } else {
                JPanel grid = new JPanel(new GridLayout(0, 2, 10, 10));
                grid.setOpaque(false);
                for (Product product : products) grid.add(tile(product));
                if (products.size() % 2 != 0) grid.add(Ui.stack());
                Ui.add(results, grid);
            }
            results.revalidate();
            results.repaint();
        };
        Ui.watch(query, refresh);
        refresh.run();

        // --- Bottom navigation actions ---
        if (admin) {
            p.action("+ Add furniture", true, () -> ui.admin.edit(null));
            ui.admin.nav(p);
        } else {
            p.action("View cart · " + ui.store.items().size() + " items", true, ui.shop::cart);
            p.action("Request a quote", false, ui.shop::quote);
        }
    }

    // --- Single product card in the catalog grid ---
    private JPanel tile(Product product) {
        JPanel tile = Ui.card();
        Ui.add(tile, Ui.photo(product, 135));
        JComponent badge = Ui.stockBadge(product);
        if (badge != null) Ui.add(tile, Ui.left(badge));
        Ui.add(tile, Ui.label(Money.format(product.cents()), 14, Theme.RED, true));
        Ui.add(tile, Ui.label(product.stock() + " in stock · " + product.category(), 11, Theme.GREEN, true));
        String size = product.size().isBlank() ? "" : " · " + product.size();
        Ui.add(tile, Ui.wrap(product.material() + size));
        Ui.add(tile, Ui.button(product.name(), false, Glyph.NONE, () -> {
            if (admin) ui.admin.edit(product);
            else ui.shop.detail(product);
        }));
        return tile;
    }

    // --- Sort options screen ---
    private void sortScreen() {
        Page p = ui.page(admin ? "ADMIN / INVENTORY" : "FIND AN ITEM", "Search & Sort",
                "Choose how items are ordered.", this::show);
        JTextField query = Ui.field(p.body(), "Search", getSearch());
        query.setHorizontalAlignment(SwingConstants.LEFT);
        JComboBox<String> options = new JComboBox<>(SORTS);
        options.setSelectedIndex(getSortIndex());
        p.add(options);
        p.action("Apply sort", true, () -> {
            setSearch(query.getText());
            setSortIndex(options.getSelectedIndex());
            show();
        });
    }
}