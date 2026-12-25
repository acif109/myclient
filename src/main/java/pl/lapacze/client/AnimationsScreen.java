package pl.lapacze.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import pl.lapacze.Card;
import pl.lapacze.Rarity;

import java.util.List;

/** Podgląd animacji każdej rzadkości. */
public class AnimationsScreen extends Screen {
    private final Screen parent;

    public AnimationsScreen(Screen parent) {
        super(Text.literal("Animacje"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        for (Rarity r : Rarity.values()) {
            String label = r.label + "  (od " + r.minPoints + " pkt)";
            addDrawableChild(ButtonWidget.builder(Text.literal(label).withColor(r.color), b -> {
                Card demo = new Card("demo", client.player.getGameProfile().getName(), r.ordinal(), 0, 0,
                        "0", "Podgląd", new ProfileComponent(client.player.getGameProfile()), List.<ItemStack>of());
                client.setScreen(new CardScreen(demo, true, "Podgląd animacji", this));
            }).dimensions(width / 2 - 90, 26 + r.ordinal() * 23, 180, 20).build());
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "ANIMACJE KART", width / 2, 10, 0xFFFFD75A);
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
