package com.jjk;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

import java.util.*;
import java.util.stream.Collectors;

public class Jjk implements ModInitializer {
    public static final String ID = "jjk";
    public static final Identifier ACTION = new Identifier(ID, "action"); // клиент -> сервер: номер слота
    public static final Identifier SYNC = new Identifier(ID, "sync");     // сервер -> клиент: данные для HUD

    public static final float MAX_ENERGY = 100f;
    public static final float ENERGY_REGEN_PER_TICK = 0.15f;   // ~3 ПЭ в секунду
    public static final float SET_REGEN_MULT = 2.5f;           // бонус полного комплекта брони
    public static final float SET_COOLDOWN_MULT = 0.75f;       // перезарядки −25% с комплектом
    public static final boolean ALLOW_REROLL = true;           // /jjk reroll доступна всем
    public static final boolean PURPLE_BREAKS_BLOCKS = true;   // «Пурпурный» ломает блоки

    static final Map<UUID, Float> ENERGY = new HashMap<>();
    static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();
    static final List<Summon> SUMMONS = new ArrayList<>();
    static final List<Task> TASKS = new ArrayList<>();

    record Summon(Entity entity, long expire) {}
    record Task(long time, Runnable run) {}

    @Override
    public void onInitialize() {
        JjkItems.register();

        // Клиент нажал клавишу способности (слот 0..3)
        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buf, sender) -> {
            int slot = buf.readVarInt();
            server.execute(() -> handleAction(player, slot));
        });

        // Случайная техника при первом входе в мир
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            JjkState st = JjkState.get(server);
            if (!st.techniques.containsKey(p.getUuid())) {
                assign(p, st, null);
            }
            ENERGY.put(p.getUuid(), MAX_ENERGY);
        });

        ServerTickEvents.END_SERVER_TICK.register(Jjk::tick);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(CommandManager.literal("jjk")
                .then(CommandManager.literal("reroll").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    if (!ALLOW_REROLL && !ctx.getSource().hasPermissionLevel(2)) {
                        ctx.getSource().sendError(Text.literal("Перевыдача техники отключена."));
                        return 0;
                    }
                    assign(p, JjkState.get(ctx.getSource().getServer()), null);
                    return 1;
                }))
                .then(CommandManager.literal("set")
                    .requires(s -> s.hasPermissionLevel(2))
                    .then(CommandManager.argument("name", StringArgumentType.word())
                        .suggests((c, b) -> CommandSource.suggestMatching(
                            Arrays.stream(Technique.values()).map(x -> x.id), b))
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            Technique t = Technique.byId(StringArgumentType.getString(ctx, "name"));
                            if (t == null) {
                                ctx.getSource().sendError(Text.literal("Нет такой техники."));
                                return 0;
                            }
                            assign(p, JjkState.get(ctx.getSource().getServer()), t);
                            return 1;
                        })))
            ));
    }

    // ---------- Техники игрока ----------

    static void assign(ServerPlayerEntity p, JjkState st, Technique forced) {
        Technique[] all = Technique.values();
        Technique current = Technique.byId(st.techniques.get(p.getUuid()));
        Technique t = forced;
        if (t == null) {
            do {
                t = all[p.getRandom().nextInt(all.length)];
            } while (t == current && all.length > 1);
        }
        st.techniques.put(p.getUuid(), t.id);
        st.markDirty();
        String list = Arrays.stream(t.abilities).map(a -> a.title).collect(Collectors.joining(", "));
        p.sendMessage(Text.literal("§6Тебе досталась врождённая техника: §e" + t.title), false);
        p.sendMessage(Text.literal("§7Способности: §f" + list), false);
        p.sendMessage(Text.literal("§7Клавиши: Z X C V — способности по порядку. Список справа на экране."), false);
        sync(p);
    }

    static Technique techniqueOf(ServerPlayerEntity p, JjkState st) {
        Technique t = Technique.byId(st.techniques.get(p.getUuid()));
        if (t == null) {
            assign(p, st, null);
            t = Technique.byId(st.techniques.get(p.getUuid()));
        }
        return t;
    }

    static float energy(ServerPlayerEntity p) {
        return ENERGY.getOrDefault(p.getUuid(), MAX_ENERGY);
    }

    /** Короткое сообщение над хотбаром (ошибки: нет ПЭ, перезарядка, нет цели). */
    static void msg(ServerPlayerEntity p, String s) {
        p.sendMessage(Text.literal(s), true);
    }

    /** Отправляет клиенту данные для интерфейса. */
    static void sync(ServerPlayerEntity p) {
        Technique t = techniqueOf(p, JjkState.get(p.getServer()));
        long now = p.getServerWorld().getTime();
        long[] cd = COOLDOWNS.get(p.getUuid());
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(t.ordinal());
        buf.writeFloat(energy(p));
        buf.writeVarInt(t.abilities.length);
        for (Ability a : t.abilities) {
            long rem = cd == null ? 0 : Math.max(0, cd[a.ordinal()] - now);
            buf.writeVarInt((int) rem);
        }
        ServerPlayNetworking.send(p, SYNC, buf);
    }

    static void addSummon(Entity e, long expire) {
        SUMMONS.add(new Summon(e, expire));
    }

    /** Выполнить действие через delay тиков (для анимаций заряда). */
    static void later(ServerWorld w, int delay, Runnable r) {
        TASKS.add(new Task(w.getTime() + delay, r));
    }

    // ---------- Действия ----------

    static void handleAction(ServerPlayerEntity p, int slot) {
        if (!p.isAlive() || p.isSpectator()) return;
        Technique t = techniqueOf(p, JjkState.get(p.getServer()));
        if (slot < 0 || slot >= t.abilities.length) return;
        use(p, t.abilities[slot]);
    }

    static void use(ServerPlayerEntity p, Ability a) {
        long now = p.getServerWorld().getTime();
        long[] cd = COOLDOWNS.computeIfAbsent(p.getUuid(), k -> new long[Ability.values().length]);
        if (now < cd[a.ordinal()]) {
            msg(p, "§c" + a.title + ": перезарядка " + ((cd[a.ordinal()] - now + 19) / 20) + " с");
            return;
        }
        float e = energy(p);
        if (e < a.cost) {
            msg(p, "§cНе хватает проклятой энергии (нужно " + (int) a.cost + ")");
            return;
        }
        if (!Abilities.cast(p, a)) return;

        p.swingHand(Hand.MAIN_HAND, true);   // анимация взмаха рукой
        boolean set = JjkItems.fullSet(p) != null;
        ENERGY.put(p.getUuid(), e - a.cost);
        cd[a.ordinal()] = now + Math.round(a.cooldown * (set ? SET_COOLDOWN_MULT : 1f));
        sync(p);
    }

    static void tick(MinecraftServer server) {
        long time = server.getOverworld().getTime();

        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            Technique set = JjkItems.fullSet(p);

            float e = energy(p);
            if (e < MAX_ENERGY) {
                float regen = ENERGY_REGEN_PER_TICK * (set != null ? SET_REGEN_MULT : 1f);
                ENERGY.put(p.getUuid(), Math.min(MAX_ENERGY, e + regen));
            }
            if (set != null && time % 20 == 0) {
                p.addStatusEffect(new StatusEffectInstance(JjkArmorItem.passive(set), 60, 0, true, false, true));
            }
            if (time % 2 == 0) {
                sync(p);
            }
        }

        // Отложенные действия (заряд способностей)
        List<Task> due = new ArrayList<>();
        TASKS.removeIf(t -> {
            if (time >= t.time()) {
                due.add(t);
                return true;
            }
            return false;
        });
        for (Task t : due) {
            try {
                t.run().run();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }

        SUMMONS.removeIf(s -> {
            if (s.entity().isRemoved()) return true;
            if (time >= s.expire()) {
                s.entity().discard();
                return true;
            }
            return false;
        });
    }
}
