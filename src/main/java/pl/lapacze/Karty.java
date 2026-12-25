package pl.lapacze;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.scoreboard.ReadableScoreboardScore;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public class Karty implements ModInitializer {
    public static final AttachmentType<List<Card>> CARDS = AttachmentRegistry.create(
            Identifier.of("lapacze", "cards"),
            b -> b.persistent(Card.CODEC.listOf()).copyOnDeath());

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Net.Find.ID, Net.Find.CODEC);
        PayloadTypeRegistry.playC2S().register(Net.Request.ID, Net.Request.CODEC);
        PayloadTypeRegistry.playS2C().register(Net.Reveal.ID, Net.Reveal.CODEC);
        PayloadTypeRegistry.playS2C().register(Net.Open.ID, Net.Open.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Net.Find.ID, (payload, context) -> {
            ServerPlayerEntity finder = context.player();
            if (finder.isSpectator()) return;
            if (finder.getServerWorld().getEntityById(payload.entityId()) instanceof ServerPlayerEntity target
                    && target != finder && !target.isInvisible()
                    && finder.squaredDistanceTo(target) <= 36 && finder.canSee(target)) {
                find(finder, target);
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(Net.Request.ID,
                (payload, context) -> open(context.player(), 0));

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
            dispatcher.register(CommandManager.literal("karty")
                .executes(ctx -> command(ctx.getSource(), 0))
                .then(CommandManager.literal("indeks").executes(ctx -> command(ctx.getSource(), 0)))
                .then(CommandManager.literal("animacje").executes(ctx -> command(ctx.getSource(), 1)))));
    }

    private static int command(ServerCommandSource source, int view)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        open(source.getPlayerOrThrow(), view);
        return 1;
    }

    private static void open(ServerPlayerEntity player, int view) {
        if (!ServerPlayNetworking.canSend(player, Net.Open.ID)) {
            player.sendMessage(Text.literal("Zainstaluj moda Karty Graczy, żeby zobaczyć karty."), false);
            return;
        }
        ServerPlayNetworking.send(player, new Net.Open(player.getAttachedOrElse(CARDS, List.of()), view));
    }

    private static void find(ServerPlayerEntity finder, ServerPlayerEntity target) {
        List<Card> cards = new ArrayList<>(finder.getAttachedOrElse(CARDS, List.of()));
        int index = -1;
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).uuid().equals(target.getUuidAsString())) index = i;
        }
        boolean isNew = index < 0;
        // Rzadkość i statystyki odświeżają się przy każdym znalezieniu.
        Card card = read(target);
        boolean upgraded = isNew || card.rarity() > cards.get(index).rarity();
        if (isNew) cards.add(card); else cards.set(index, card);
        finder.setAttached(CARDS, List.copyOf(cards));
        ServerPlayNetworking.send(finder, new Net.Reveal(card, isNew));

        if (upgraded && card.rarity() >= Rarity.LEGENDARNY.ordinal()) {
            finder.server.getPlayerManager().broadcast(Text.literal("★ " + finder.getGameProfile().getName()
                    + " trafił(a) kartę " + card.tier().label + ": " + card.name())
                    .withColor(card.tier().color), false);
        }
    }

    private static Card read(ServerPlayerEntity p) {
        List<net.minecraft.item.ItemStack> items = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            items.add(p.getEquippedStack(slot).copy());
        }
        Scoreboard board = p.server.getScoreboard();
        // Pieniądze: punkty z tablicy wyników "money". Ranga: drużyna gracza.
        String money = "brak";
        int amount = 0;
        ScoreboardObjective objective = board.getNullableObjective("money");
        if (objective != null) {
            ReadableScoreboardScore score = board.getScore(p, objective);
            amount = score == null ? 0 : score.getScore();
            money = String.valueOf(amount);
        }
        Team team = board.getScoreHolderTeam(p.getNameForScoreboard());
        String rank = team == null ? "Gracz" : team.getDisplayName().getString();

        int kills = p.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.PLAYER_KILLS));
        int deaths = p.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.DEATHS));
        // Ranga liczy się po nazwie drużyny i po nazwie wyświetlanej.
        String rankKey = team == null ? "" : team.getName() + " " + rank;
        int rarity = Rarity.fromStats(amount, kills, deaths, rankKey).ordinal();

        return new Card(p.getUuidAsString(), p.getGameProfile().getName(), rarity, kills, deaths,
                money, rank, new ProfileComponent(p.getGameProfile()), items);
    }
}
