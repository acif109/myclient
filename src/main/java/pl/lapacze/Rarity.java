package pl.lapacze;

import java.util.Locale;

/** Rzadkość zależy od punktów. Tu zmienisz progi i wagi. */
public enum Rarity {
    ZWYKLY("ZWYKŁY", 0xB0B0B0, 0),
    RZADKI("RZADKI", 0x3C8CFF, 10),
    EPICKI("EPICKI", 0xA546F0, 20),
    MITYCZNY("MITYCZNY", 0xFF3C50, 32),
    LEGENDARNY("LEGENDARNY", 0xFFB41E, 45),
    ULTRA("ULTRA LEGENDARNY", 0x28F0DC, 60),
    NIEMOZLIWY("NIEMOŻLIWY", 0xFFFFFF, 75);

    public final String label;
    public final int color;
    public final int minPoints;

    Rarity(String label, int color, int minPoints) {
        this.label = label;
        this.color = color;
        this.minPoints = minPoints;
    }

    public static Rarity fromStats(int money, int kills, int deaths, String rank) {
        String r = rank.toLowerCase(Locale.ROOT);
        boolean owner = r.contains("właściciel") || r.contains("wlasciciel") || r.contains("owner");

        double points = Math.min(36, Math.log10(Math.max(0, money) + 1.0) * 6); // max przy 1 000 000
        points += Math.min(35, kills * 0.5);                                   // max przy 70 zabójstwach
        points -= Math.min(15, deaths * 0.25);
        if (owner) points += 30;
        else if (r.contains("admin")) points += 20;
        else if (r.contains("mod")) points += 15;
        else if (r.contains("vip")) points += 10;

        Rarity result = ZWYKLY;
        for (Rarity rarity : values()) {
            if (points >= rarity.minPoints) result = rarity;
        }
        // Właściciel jest co najmniej mityczny.
        if (owner && result.ordinal() < MITYCZNY.ordinal()) result = MITYCZNY;
        return result;
    }
}
