package pl.lapacze;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.List;

public final class Net {
    private static <T extends CustomPayload> CustomPayload.Id<T> id(String path) {
        return new CustomPayload.Id<>(Identifier.of("lapacze", path));
    }

    /** Klient -> serwer: naciśnięto J na graczu. */
    public record Find(int entityId) implements CustomPayload {
        public static final CustomPayload.Id<Find> ID = id("find");
        public static final PacketCodec<RegistryByteBuf, Find> CODEC =
                PacketCodecs.VAR_INT.xmap(Find::new, Find::entityId).cast();
        public CustomPayload.Id<Find> getId() { return ID; }
    }

    /** Klient -> serwer: poproś o indeks. */
    public record Request(int unused) implements CustomPayload {
        public static final CustomPayload.Id<Request> ID = id("request");
        public static final PacketCodec<RegistryByteBuf, Request> CODEC =
                PacketCodecs.VAR_INT.xmap(Request::new, Request::unused).cast();
        public CustomPayload.Id<Request> getId() { return ID; }
    }

    public record Reveal(Card card, boolean isNew) implements CustomPayload {
        public static final CustomPayload.Id<Reveal> ID = id("reveal");
        public static final PacketCodec<RegistryByteBuf, Reveal> CODEC = PacketCodec.tuple(
                Card.PACKET, Reveal::card, PacketCodecs.BOOLEAN, Reveal::isNew, Reveal::new);
        public CustomPayload.Id<Reveal> getId() { return ID; }
    }

    /** view: 0 = indeks, 1 = animacje. */
    public record Open(List<Card> cards, int view) implements CustomPayload {
        public static final CustomPayload.Id<Open> ID = id("open");
        public static final PacketCodec<RegistryByteBuf, Open> CODEC = PacketCodec.tuple(
                Card.PACKET.collect(PacketCodecs.toList()), Open::cards,
                PacketCodecs.VAR_INT, Open::view, Open::new);
        public CustomPayload.Id<Open> getId() { return ID; }
    }
}
