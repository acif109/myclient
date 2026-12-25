package pl.lapacze;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

import java.util.List;

public record Card(String uuid, String name, int rarity, int kills, int deaths, String money,
                   String rank, ProfileComponent profile, List<ItemStack> items) {
    public static final Codec<Card> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("uuid").forGetter(Card::uuid),
            Codec.STRING.fieldOf("name").forGetter(Card::name),
            Codec.INT.fieldOf("rarity").forGetter(Card::rarity),
            Codec.INT.fieldOf("kills").forGetter(Card::kills),
            Codec.INT.fieldOf("deaths").forGetter(Card::deaths),
            Codec.STRING.fieldOf("money").forGetter(Card::money),
            Codec.STRING.fieldOf("rank").forGetter(Card::rank),
            ProfileComponent.CODEC.fieldOf("profile").forGetter(Card::profile),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("items").forGetter(Card::items)
    ).apply(i, Card::new));

    public static final PacketCodec<RegistryByteBuf, Card> PACKET = PacketCodecs.registryCodec(CODEC);

    public Rarity tier() {
        return Rarity.values()[Math.floorMod(rarity, Rarity.values().length)];
    }
}
