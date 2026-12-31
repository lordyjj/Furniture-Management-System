package dlmworks.ui;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;

public final class Page {
    private JPanel body;
    private JPanel actions;

    Page(JPanel body, JPanel actions) {
        this.body = body;
        this.actions = actions;
    }

    // --- Getters and Setters ---
    public JPanel getBody() { return body; }
    public void setBody(JPanel body) { this.body = body; }

    public JPanel getActions() { return actions; }
    public void setActions(JPanel actions) { this.actions = actions; }

    // --- Convenience methods ---
    JPanel body() { return getBody(); }
    JPanel actions() { return getActions(); }

    // --- Adds a component to the scrolling body ---
    void add(JComponent child) {
        Ui.add(getBody(), child);
    }

    // --- Adds a rounded button to the bottom action bar ---
    JButton action(String title, boolean primary, Runnable click) {
        JButton b = Ui.button(title, primary, click);
        Ui.add(getActions(), b);
        return b;
    }
}