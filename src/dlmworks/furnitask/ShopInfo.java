package dlmworks.furnitask;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Everything about the shop that you may want to change: name, contacts, fees, limits. */
public final class ShopInfo {
    private ShopInfo() {}

    public static final String NAME = "Bobong Ongkit Salona";
    public static final String TAGLINE = "FURNITURE & GLASS ALUMINUM SUPPLY";
    public static final String PHONES = "0909-1958-277 / 0956-0192-054";
    public static final String ADDRESS = "Purok-8, Pob., Manticao, Misamis Oriental";

    /** An item with this many units or fewer is shown as "Only N left". */
    public static final int LOW_STOCK = 3;

    public static final String PAY_COD = "Cash on Delivery (COD)";
    public static final String PAY_ONLINE = "Online Payment";
    public static final String PAY_DOWN = "Down payment (50%)";

    /** SAMPLE delivery fees in centavos per municipality. Replace with your real rates. */
    private static final Map<String, Long> FEES = new LinkedHashMap<>();
    static {
        FEES.put("Manticao", 0L);
        FEES.put("Naawan", 30_000L);
        FEES.put("Lugait", 40_000L);
        FEES.put("Initao", 50_000L);
        FEES.put("Opol", 80_000L);
        FEES.put("Cagayan de Oro", 100_000L);
    }

    /** Fee for any town that is not in the list above (SAMPLE value). */
    public static final long OTHER_FEE = 150_000L;

    public static java.util.List<String> municipalities() {
        return java.util.List.copyOf(FEES.keySet());
    }

    /** Delivery fee in centavos for a municipality typed or picked by the customer. */
    public static long feeFor(String municipality) {
        String key = municipality == null ? "" : municipality.strip().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Long> e : FEES.entrySet()) {
            if (e.getKey().toLowerCase(Locale.ROOT).equals(key)) return e.getValue();
        }
        return OTHER_FEE;
    }
}
