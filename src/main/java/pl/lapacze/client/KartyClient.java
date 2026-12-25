package pl.lapacze.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;
import pl.lapacze.Net;

public class KartyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBinding find = key("key.lapacze.find", GLFW.GLFW_KEY_J);
        KeyBinding index = key("key.lapacze.index", GLFW.GLFW_KEY_K);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (find.wasPressed()) {
                if (client.player == null || !ClientPlayNetworking.canSend(Net.Find.ID)) continue;
                if (client.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof PlayerEntity) {
                    ClientPlayNetworking.send(new Net.Find(hit.getEntity().getId()));
                } else {
                    client.player.sendMessage(Text.literal("Podejdź i wyceluj w gracza."), true);
                }
            }
            while (index.wasPressed()) {
                if (ClientPlayNetworking.canSend(Net.Request.ID)) ClientPlayNetworking.send(new Net.Request(0));
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Net.Reveal.ID, (payload, context) ->
                context.client().setScreen(new CardScreen(payload.card(), true,
                        payload.isNew() ? "NOWA KARTA!" : "Karta zaktualizowana", null)));
        ClientPlayNetworking.registerGlobalReceiver(Net.Open.ID, (payload, context) -> {
            IndexScreen screen = new IndexScreen(payload.cards());
            context.client().setScreen(payload.view() == 1 ? new AnimationsScreen(screen) : screen);
        });
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding(name, InputUtil.Type.KEYSYM, code, "category.lapacze"));
    }
}
