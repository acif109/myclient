package pl.lapacze.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.lapacze.Card;
import pl.lapacze.Rarity;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class IndexScreen extends Screen {
    private static final int SIDE = 112, CW = 66, CH = 76, GAP = 8, ROW = 19;
    private static final int GOLD = 0xFFFFD75A, GREY = 0xFF8A90B0;

    private final List<Card> all;
    private List<Card> shown;
    private Rarity filter; // null = wszystkie
    private String query = "";
    private int page;
    private int px, py, pw, ph;

    public IndexScreen(List<Card> cards) {
        super(Text.literal("Indeks kart"));
        this.all = cards.stream().sorted(Comparator.comparingInt(Card::rarity).reversed()
                .thenComparing(Card::name, String.CASE_INSENSITIVE_ORDER)).toList();
        this.shown = all;
    }

    @Override
    protected void init() {
        pw = Math.min(width - 12, 430);
        ph = Math.min(height - 12, 260);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        TextFieldWidget search = new TextFieldWidget(textRenderer, px + pw - 118, py + 8, 108, 16,
                Text.literal("Szukaj"));
        search.setPlaceholder(Text.literal("Szukaj nicku..."));
        search.setText(query);
        search.setChangedListener(s -> {
            query = s;
            page = 0;
            refresh();
        });
        addDrawableChild(search);

        button("<", px + SIDE + 8, 20, () -> turn(-1));
        button(">", px + pw - 28, 20, () -> turn(1));
        button("▶ Animacje", px + SIDE / 2 + pw / 2 - 45, 90,
                () -> client.setScreen(new AnimationsScreen(this)));
        refresh();
    }

    private void button(String label, int x, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run())
                .dimensions(x, py + ph - 24, w, 18).build());
    }

    private void refresh() {
        String q = query.toLowerCase(Locale.ROOT);
        shown = all.stream()
                .filter(c -> filter == null || c.tier() == filter)
                .filter(c -> c.name().toLowerCase(Locale.ROOT).contains(q))
                .toList();
        page = Math.min(page, pages() - 1);
    }

    private int columns() { return Math.max(1, (pw - SIDE - 16 + GAP) / (CW + GAP)); }
    private int rows() { return Math.max(1, (ph - 62 + GAP) / (CH + GAP)); }
    private int perPage() { return columns() * rows(); }
    private int pages() { return Math.max(1, (shown.size() + perPage() - 1) / perPage()); }
    private void turn(int by) { page = Math.max(0, Math.min(pages() - 1, page + by)); }

    private int cardX(int slot) {
        int gridWidth = columns() * (CW + GAP) - GAP;
        return px + SIDE + (pw - SIDE - gridWidth) / 2 + slot % columns() * (CW + GAP);
    }

    private int cardY(int slot) { return py + 34 + slot / columns() * (CH + GAP); }

    /** Indeks karty pod myszką albo -1. */
    private int at(double mx, double my) {
        for (int slot = 0, i = page * perPage(); slot < perPage() && i < shown.size(); slot++, i++) {
            if (mx >= cardX(slot) && mx < cardX(slot) + CW && my >= cardY(slot) && my < cardY(slot) + CH) return i;
        }
        return -1;
    }

    /** Wiersz filtra pod myszką (0 = wszystkie) albo -1. */
    private int filterAt(double mx, double my) {
        int row = (int) Math.floor((my - (py + 34)) / ROW);
        boolean inside = mx >= px + 4 && mx < px + SIDE - 4 && my >= py + 34;
        return inside && row <= Rarity.values().length ? row : -1;
    }

    // Panel rysujemy jako tło, żeby przyciski i wyszukiwarka były na wierzchu.
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(px - 2, py - 2, px + pw + 2, py + ph + 2, GOLD);
        ctx.fillGradient(px, py, px + pw, py + ph, 0xF01C1F36, 0xF00B0C15);
        ctx.fill(px, py, px + pw, py + 30, 0xFF262A4A);
        ctx.fill(px, py + 30, px + SIDE, py + ph, 0x60000000);

        ctx.drawTextWithShadow(textRenderer, "✦ INDEKS KART", px + 10, py + 7, GOLD);
        ctx.drawTextWithShadow(textRenderer, "Zebrane karty: " + all.size(), px + 10, py + 18, GREY);

        for (int row = 0; row <= Rarity.values().length; row++) {
            Rarity r = row == 0 ? null : Rarity.values()[row - 1];
            int y = py + 34 + row * ROW;
            int color = r == null ? GOLD : CardScreen.color(r);
            boolean active = filter == r;
            if (active || filterAt(mouseX, mouseY) == row) {
                ctx.fill(px + 4, y, px + SIDE - 4, y + ROW - 2, active ? 0x50FFFFFF : 0x28FFFFFF);
            }
            ctx.fill(px + 4, y, px + 7, y + ROW - 2, color);
            String label = r == null ? "WSZYSTKIE" : r == Rarity.ULTRA ? "ULTRA LEG." : r.label;
            String count = String.valueOf(all.stream().filter(c -> r == null || c.tier() == r).count());
            ctx.drawTextWithShadow(textRenderer, label, px + 11, y + 5, color);
            ctx.drawTextWithShadow(textRenderer, count, px + SIDE - 7 - textRenderer.getWidth(count), y + 5, GREY);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawTextWithShadow(textRenderer, (page + 1) + "/" + pages(), px + SIDE + 34, py + ph - 19, GREY);
        if (shown.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer,
                    all.isEmpty() ? "Wyceluj w gracza i naciśnij J" : "Brak pasujących kart",
                    px + (pw + SIDE) / 2, py + ph / 2, GREY);
        }

        int hovered = at(mouseX, mouseY);
        for (int slot = 0, i = page * perPage(); slot < perPage() && i < shown.size(); slot++, i++) {
            Card card = shown.get(i);
            int color = CardScreen.color(card.tier());
            int x = cardX(slot), y = cardY(slot) - (i == hovered ? 3 : 0);
            if (i == hovered) {
                ctx.fill(x - 4, y - 4, x + CW + 4, y + CH + 4, color & 0x00FFFFFF | 0x55000000);
            }
            ctx.fill(x + 3, y + 3, x + CW + 3, y + CH + 3, 0x80000000); // cień
            ctx.fill(x - 1, y - 1, x + CW + 1, y + CH + 1, color);
            ctx.fillGradient(x, y, x + CW, y + CH, 0xFF2A2E4E, 0xFF101120);
            ctx.fillGradient(x, y, x + CW, y + 48, color & 0x00FFFFFF | 0x60000000, 0x00000000);

            var m = ctx.getMatrices();
            m.push();
            m.translate(x + CW / 2f - 20, y + 6, 0);
            m.scale(2.5f, 2.5f, 1);
            ctx.drawItem(CardScreen.head(card), 0, 0);
            m.pop();

            ctx.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(card.name(), CW - 4),
                    x + CW / 2, y + 51, 0xFFFFFFFF);
            // Gwiazdki: im rzadsza karta, tym więcej
            ctx.drawCenteredTextWithShadow(textRenderer, "★".repeat(card.tier().ordinal() + 1),
                    x + CW / 2, y + 64, color);
        }

        if (hovered >= 0) {
            Card c = shown.get(hovered);
            ctx.drawTooltip(textRenderer, List.of(
                    Text.literal(c.name()),
                    Text.literal(c.tier().label).withColor(c.tier().color),
                    Text.literal("Ranga: " + c.rank()),
                    Text.literal("Pieniądze: " + c.money()),
                    Text.literal("Zabójstwa: " + c.kills() + "  Śmierci: " + c.deaths())), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int row = filterAt(mx, my);
        if (row >= 0) {
            filter = row == 0 ? null : Rarity.values()[row - 1];
            page = 0;
            refresh();
            return true;
        }
        int i = at(mx, my);
        if (i >= 0) {
            client.setScreen(new CardScreen(shown.get(i), false, "Twoja karta", this));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        turn(vertical < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
