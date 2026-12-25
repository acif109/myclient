package pl.lapacze.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import pl.lapacze.Card;
import pl.lapacze.Rarity;

/** Karta z animacją: wjazd, obrót, błysk i iskry. */
public class CardScreen extends Screen {
    private static final int W = 150, H = 200;

    private final Card card;
    private final boolean animate;
    private final String header;
    private final Screen parent;
    private long start;
    private boolean soundPlayed;

    public CardScreen(Card card, boolean animate, String header, Screen parent) {
        super(Text.literal("Karta"));
        this.card = card;
        this.animate = animate;
        this.header = header;
        this.parent = parent;
        this.start = Util.getMeasuringTimeMs();
    }

    static int color(Rarity r) {
        if (r != Rarity.NIEMOZLIWY) return 0xFF000000 | r.color;
        float hue = (Util.getMeasuringTimeMs() % 2000) / 2000f;
        return 0xFF000000 | MathHelper.hsvToRgb(hue, 0.8f, 1f);
    }

    static ItemStack head(Card card) {
        ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
        stack.set(DataComponentTypes.PROFILE, card.profile());
        return stack;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Rarity rarity = card.tier();
        int tier = rarity.ordinal();
        int color = color(rarity);
        // Im rzadsza karta, tym dłuższe napięcie.
        float reveal = 800 + tier * 250;
        float time = animate ? Util.getMeasuringTimeMs() - start : reveal + 5000;
        float t = Math.min(1f, time / reveal);
        boolean front = t > 0.5f;

        if (time >= reveal && animate && !soundPlayed) {
            soundPlayed = true;
            client.getSoundManager().play(PositionedSoundInstance.master(
                    tier >= Rarity.LEGENDARNY.ordinal() ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE
                            : SoundEvents.ENTITY_PLAYER_LEVELUP, 1f));
        }

        float cx = width / 2f, cy = height / 2f + 6;
        float scale = Math.min(1f, (height - 30f) / H);
        if (tier >= 3 && t > 0.3f && t < 1f) cx += MathHelper.sin(time / 15f) * tier;
        float slide = (1 - Math.min(1f, t * 3)) * height;

        // Iskry wokół karty
        if (time > reveal) {
            float age = (time - reveal) / 1000f;
            for (int i = 0; i < 20 + tier * 20; i++) {
                float angle = i * 2.39996f;
                float dist = ((age * (40 + i % 7 * 12)) + i * 9) % 220 + 40;
                int x = (int) (cx + MathHelper.cos(angle) * dist);
                int y = (int) (cy + MathHelper.sin(angle) * dist);
                int size = 1 + i % 3;
                ctx.fill(x, y, x + size, y + size, color);
            }
        }

        float flip = t < 1f ? Math.abs(MathHelper.cos(t * (float) Math.PI * 3)) : 1f;
        var m = ctx.getMatrices();
        m.push();
        m.translate(cx, cy + slide, 0);
        m.scale(scale * Math.max(0.04f, flip), scale, 1);
        m.translate(-W / 2f, -H / 2f, 0);

        ctx.fill(-4, -4, W + 4, H + 4, color);
        ctx.fillGradient(0, 0, W, H, 0xFF252840, 0xFF0D0E18);
        if (!front) {
            ctx.drawBorder(8, 8, W - 16, H - 16, color);
            ctx.drawCenteredTextWithShadow(textRenderer, "?", W / 2, H / 2 - 4, color);
        } else {
            ctx.fill(0, 0, W, 18, color);
            ctx.drawCenteredTextWithShadow(textRenderer, rarity.label, W / 2, 5, 0xFFFFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, card.name(), W / 2, 24, 0xFFFFFFFF);

            m.push();
            m.translate(W / 2f - 32, 36, 0);
            m.scale(4, 4, 1);
            ctx.drawItem(head(card), 0, 0);
            m.pop();

            line(ctx, "Ranga", card.rank(), 108);
            line(ctx, "Pieniądze", card.money(), 120);
            line(ctx, "Zabójstwa", String.valueOf(card.kills()), 132);
            line(ctx, "Śmierci", String.valueOf(card.deaths()), 144);
            for (int i = 0; i < card.items().size() && i < 6; i++) {
                int x = 9 + i * 22;
                ctx.fill(x, 164, x + 20, 184, 0xFF34385A);
                ctx.drawItem(card.items().get(i), x + 2, 166);
            }
        }
        m.pop();

        // Biały błysk w chwili odsłonięcia
        if (time > reveal && time < reveal + 350) {
            int alpha = (int) (180 * (1 - (time - reveal) / 350f));
            ctx.fill(0, 0, width, height, alpha << 24 | 0xFFFFFF);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, header, width / 2, 6, color);

        // Po najechaniu na przedmiot pokaż nazwę i enchanty
        if (t >= 1f) {
            float lx = (mouseX - cx) / scale + W / 2f;
            float ly = (mouseY - cy) / scale + H / 2f;
            for (int i = 0; i < card.items().size() && i < 6; i++) {
                int x = 9 + i * 22;
                ItemStack item = card.items().get(i);
                if (!item.isEmpty() && lx >= x && lx < x + 20 && ly >= 164 && ly < 184) {
                    ctx.drawItemTooltip(textRenderer, item, mouseX, mouseY);
                }
            }
        }
    }

    private void line(DrawContext ctx, String label, String value, int y) {
        ctx.drawTextWithShadow(textRenderer, label, 10, y, 0xFF9AA0C0);
        ctx.drawTextWithShadow(textRenderer, value, W - 10 - textRenderer.getWidth(value), y, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
