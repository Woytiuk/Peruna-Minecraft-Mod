package com.peruna.perunamod.arena;

import com.peruna.perunamod.Peruna;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;

/** Runs a fight: one wave after another until everyone around has fallen or left, or won. Winners each get their own prize. */
public class ArenaGongEntity extends BlockEntity {
    static final ResourceKey<LootTable> PRIZE = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "arena/prize"));
    private static final double RADIUS = 26;
    private static final int SPAWN_DISTANCE = 8;
    private static final int BREAK_BETWEEN_WAVES = 20 * 4;
    private static final int GIVE_UP_AFTER = 20 * 10;
    // shortcut: breaking the gong and putting it back skips the rest; save the time in the level if arenas become too easy a source of Logos
    private static final int REST = 20 * 60 * 20; // a Minecraft day

    /** The wave being fought, counting from 1, or 0 when there is no fight. */
    private int wave;
    private int sent;
    private final List<UUID> fighters = new ArrayList<>();
    private long readyAt;
    private int waited;
    private int empty;
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);

    public ArenaGongEntity(BlockPos pos, BlockState state) {
        super(Arena.GONG_ENTITY.get(), pos, state);
    }

    int wave() {
        return wave;
    }

    List<UUID> fighters() {
        return fighters;
    }

    private static List<Wave> waves(ServerLevel level) {
        return level.registryAccess().lookupOrThrow(Wave.REGISTRY).listElements().map(Holder::value).sorted(Comparator.comparingInt(Wave::order)).toList();
    }

    void strike(ServerLevel level, Player player) {
        level.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2, 0.5F);
        if (wave > 0) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.displayClientMessage(Component.translatable("arena.peruna.peaceful"), true);
        } else if (level.getGameTime() < readyAt) {
            player.displayClientMessage(Component.translatable("arena.peruna.rest", (readyAt - level.getGameTime()) / 20 / 60 + 1), true);
        } else {
            level.playSound(null, worldPosition, SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 32, 1);
            send(level, 1);
        }
    }

    private void send(ServerLevel level, int number) {
        wave = number;
        waited = 0;
        empty = 0;
        fighters.clear();
        var waves = waves(level);
        for (var group : waves.get(number - 1).fighters()) for (int i = 0; i < group.count(); i++) enter(level, group.mob());
        sent = fighters.size();
        bar.setName(Component.translatable("arena.peruna.wave", number, waves.size()));
        bar.setProgress(1);
        setChanged();
    }

    private void enter(ServerLevel level, EntityType<?> type) {
        var spot = worldPosition.above();
        for (int tries = 0; tries < 20; tries++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            var tried = worldPosition.offset((int) Math.round(Math.cos(angle) * SPAWN_DISTANCE), 0, (int) Math.round(Math.sin(angle) * SPAWN_DISTANCE));
            if (!level.noCollision(type.getSpawnAABB(tried.getX() + 0.5, tried.getY(), tried.getZ() + 0.5))) continue;
            spot = tried;
            break;
        }
        if (!(type.spawn(level, spot, EntitySpawnReason.EVENT) instanceof Mob fighter)) return;
        fighter.setPersistenceRequired();
        fighter.setTarget(level.getNearestPlayer(fighter, RADIUS));
        fighters.add(fighter.getUUID());
    }

    void tick(ServerLevel level) {
        if (wave == 0) return;
        var players = level.getEntitiesOfClass(ServerPlayer.class, new AABB(worldPosition).inflate(RADIUS), player -> player.isAlive() && !player.isSpectator());
        for (var watching : List.copyOf(bar.getPlayers())) if (!players.contains(watching)) bar.removePlayer(watching);
        players.forEach(bar::addPlayer);
        empty = players.isEmpty() ? empty + 1 : 0;
        if (empty > GIVE_UP_AFTER) {
            end(level);
            return;
        }

        fighters.removeIf(id -> !(level.getEntity(id) instanceof LivingEntity fighter) || !fighter.isAlive());
        bar.setProgress(sent == 0 ? 0 : (float) fighters.size() / sent);
        if (!fighters.isEmpty() || ++waited < BREAK_BETWEEN_WAVES) return;
        if (wave < waves(level).size()) {
            level.playSound(null, worldPosition, SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 32, 1);
            send(level, wave + 1);
        } else {
            players.forEach(winner -> reward(level, winner));
            readyAt = level.getGameTime() + REST;
            end(level);
        }
    }

    private void reward(ServerLevel level, ServerPlayer winner) {
        var prize = level.getServer().reloadableRegistries().getLootTable(PRIZE).getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY));
        prize.forEach(item -> winner.getInventory().placeItemBackInInventory(item));
        winner.displayClientMessage(Component.translatable("arena.peruna.won"), false);
        winner.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1, 1);
    }

    /** Clears whatever is still standing, so a lost fight leaves nothing behind. */
    private void end(ServerLevel level) {
        for (UUID id : fighters) if (level.getEntity(id) instanceof Mob fighter) fighter.discard();
        fighters.clear();
        wave = 0;
        bar.removeAllPlayers();
        setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server) end(server);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        bar.removeAllPlayers();
    }

    // A fight goes on where it was after the world is closed in the middle of it.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("wave", wave);
        output.putInt("sent", sent);
        output.putLong("ready_at", readyAt);
        output.store("fighters", UUIDUtil.CODEC.listOf(), List.copyOf(fighters));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        wave = input.getIntOr("wave", 0);
        sent = input.getIntOr("sent", 0);
        readyAt = input.getLongOr("ready_at", 0);
        fighters.clear();
        fighters.addAll(input.read("fighters", UUIDUtil.CODEC.listOf()).orElse(List.of()));
    }
}
