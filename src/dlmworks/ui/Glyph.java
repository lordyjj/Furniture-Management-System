package dlmworks.ui;

import java.util.Locale;

enum Glyph {
    NONE, BACK, ARROW, PLUS, CLOSE, CHECK, SORT, TRASH, CART, EDIT, BOX, LIST,
    USER, LOGOUT, LOGIN, KEY, PHOTO, STORE, EYE, HOME, CHART, DOWNLOAD;

    // --- Picks the best icon for a button from its label text ---
    static Glyph forTitle(String title) {
        String s = title.toLowerCase(Locale.ROOT);
        if (s.contains("backup") || s.contains("back up") || s.startsWith("export")) return DOWNLOAD;
        if (s.startsWith("back")) return BACK;
        if (s.startsWith("delete") || s.startsWith("remove")) return TRASH;
        if (s.startsWith("+") || s.startsWith("add item")) return PLUS;
        if (s.startsWith("add to cart") || s.startsWith("view cart")) return CART;
        if (s.startsWith("continue shopping") || s.startsWith("browse")) return STORE;
        if (s.startsWith("continue to payment")) return ARROW;
        if (s.startsWith("place order") || s.startsWith("confirm") || s.startsWith("pay 50%")
                || s.startsWith("mark") || s.startsWith("save") || s.startsWith("apply")
                || s.startsWith("record") || s.startsWith("send")) return CHECK;
        if (s.startsWith("edit")) return EDIT;
        if (s.equals("clear")) return CLOSE;
        if (s.equals("sort")) return SORT;
        if (s.contains("login") || s.equals("try again")) return LOGIN;
        if (s.startsWith("forgot") || s.startsWith("request password")) return KEY;
        if (s.startsWith("log out")) return LOGOUT;
        if (s.startsWith("dashboard")) return HOME;
        if (s.equals("inventory")) return BOX;
        if (s.startsWith("orders") || s.startsWith("quotes") || s.startsWith("request a quote")) return LIST;
        if (s.startsWith("reports")) return CHART;
        if (s.equals("account") || s.startsWith("create account")) return USER;
        if (s.contains("photo")) return PHOTO;
        if (s.startsWith("view order")) return EYE;
        return NONE;
    }
}