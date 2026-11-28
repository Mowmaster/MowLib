package com.mowmaster.mowlib.dungeon;

import com.mowmaster.mowlib.structure.LiveTemplates;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

// An instanced dungeon: one dimension where each run is built in its own region (a slot of its DungeonGrid; the runs
// are kept in DungeonData), reused once the run closes, so no new dimension is needed per run. A mod extends this for
// its dungeon, makes one instance and registers it (Dungeons.register) from its mod constructor; Dungeons handles the
// events for every registered dungeon:
//   Going in      the mod decides when (a portal, an item...), makes or finds the run (data(server).create(...), its
//                 builder recording what it built in the run) and calls sendIn: the player's way back is kept (the
//                 return attachment) and they arrive at the run's spawn. leave takes them back.
//   Dying         they wake at their way back, not in the dungeon; if keepsInventory(), with everything they had,
//                 experience too (the kept attachment). Other deaths inside: onDeath.
//   Logging in    inside a run that's closed (or not theirs): back out
//   The boss      wakes when a player steps into the run's arena (spawnBoss: the mod makes it; it's tagged as the run's,
//                 added and remembered, and the run goes BOSS); if it goes missing without dying the run opens again for
//                 the next visitor. The mod calls complete when it's beaten (onComplete).
//   Blocks        the walls round the run's rooms (DungeonRun.isShell) can't be broken; other blocks: breakInside (the
//                 mod may phase them, or allow it), else they can't either (unbreakableMessage). Blocks players place
//                 can be taken back. Explosions and mobs break nothing; no portals can be lit; no spawn can be set.
//   Entities      ones turning up outside a run, in a closed one, or tagged as an earlier run's (claim; its chunks
//                 loading again with its old mobs in them) don't stay
//   Upkeep        each second: a run with nobody in it for closeAfter() ticks closes (onClosed) and the entities in it
//                 go; upkeep(...) runs for every run still going. Its slot is cleared and rebuilt by the next run that
//                 takes it (LiveTemplates.clear(level, previous.interiors)).
// The two attachments (ReturnPoint.CODEC, KeptInventory.CODEC, defaults NONE) are the mod's, registered under its id:
//   AttachmentType.builder(() -> ReturnPoint.NONE).serialize(ReturnPoint.CODEC.fieldOf("my_dungeon_return")).build()
public abstract class Dungeon<R extends DungeonRun>
{
    public final ResourceKey<Level> level;
    public final DungeonGrid grid;
    // Entities a run puts in its region carry this and its run number (claim)
    public final String runTag;
    private final Supplier<AttachmentType<ReturnPoint>> returnPoint;
    private final Supplier<AttachmentType<KeptInventory>> kept;

    protected Dungeon(ResourceKey<Level> level, DungeonGrid grid, String runTag, Supplier<AttachmentType<ReturnPoint>> returnPoint,
                      Supplier<AttachmentType<KeptInventory>> kept)
    {
        this.level = level;
        this.grid = grid;
        this.runTag = runTag;
        this.returnPoint = returnPoint;
        this.kept = kept;
    }

    // ---- what the mod gives ----

    // Its runs (its DungeonData's SavedDataType: server.getDataStorage().computeIfAbsent(TYPE))
    public abstract DungeonData<R> data(MinecraftServer server);

    // Ticks a run stays open with nobody in it
    protected int closeAfter()
    {
        return 20 * 60;
    }

    // Whether players dying inside keep everything (else they drop it as anywhere)
    protected boolean keepsInventory()
    {
        return true;
    }

    // Each second, for each run still going, after its occupancy is checked (before its boss wakes)
    protected void upkeep(ServerLevel level, DungeonData<R> data, R run, List<ServerPlayer> inside) {}

    // The run's boss, made and placed (not yet added to the level), or null for none; Dungeon tags it as the run's,
    // adds it and remembers it, and the run goes BOSS
    protected @Nullable Entity spawnBoss(ServerLevel level, R run)
    {
        return null;
    }

    protected void onBossWoke(ServerLevel level, R run, Entity boss, List<ServerPlayer> inside) {}

    // The run is won (complete was called): e.g. open the way out, tell the players
    protected void onComplete(ServerLevel level, DungeonData<R> data, R run, @Nullable Entity cause) {}

    // Something other than a player died in the dungeon (run: the run where, if any)
    protected void onDeath(ServerLevel level, @Nullable R run, LivingEntity entity) {}

    // A player (not creative) broke a block inside a run that isn't its walls or theirs: true if the mod dealt with it
    // (e.g. phased it for a while); the break itself is always cancelled
    protected boolean breakInside(ServerLevel level, Player player, R run, BlockPos pos)
    {
        return false;
    }

    protected Component unbreakableMessage()
    {
        return Component.translatable("mowlib.dungeon.unbreakable");
    }

    protected void onClosed(ServerLevel level, R run) {}

    // ---- the API ----

    public boolean is(Level level)
    {
        return level.dimension() == this.level;
    }

    public @Nullable ServerLevel level(MinecraftServer server)
    {
        return server.getLevel(level);
    }

    public BlockPos origin(int slot)
    {
        return grid.origin(slot);
    }

    public int slotAt(BlockPos pos)
    {
        return grid.slotAt(pos);
    }

    public String runTag(DungeonRun run)
    {
        return runTag + run.run;
    }

    // Marks an entity spawned in the dungeon (by a room's spawner...) as its run's
    public void claim(ServerLevel level, Entity entity)
    {
        if (!is(level)) return;
        R run = data(level.getServer()).at(entity.blockPosition());
        if (run != null) entity.addTag(runTag(run));
    }

    public ReturnPoint returnPoint(Player player)
    {
        return player.getData(returnPoint.get());
    }

    // Into a run, remembering their way back (back: where and facing which way; its run is set to this run's)
    public void sendIn(ServerPlayer player, R run, ResourceKey<Level> backDimension, Vec3 backPos, float backYaw)
    {
        ServerLevel dungeon = level(player.level().getServer());
        if (dungeon == null) return;
        player.setData(returnPoint.get(), new ReturnPoint(backDimension, backPos, backYaw, run.run));
        player.teleport(new TeleportTransition(dungeon, Vec3.atBottomCenterOf(run.spawn), Vec3.ZERO, run.spawnYaw, 0.0F, TeleportTransition.PLAY_PORTAL_SOUND));
    }

    // Back to where they came in (or, not knowing, to their own spawn)
    public void leave(ServerPlayer player)
    {
        ReturnPoint point = player.getData(returnPoint.get());
        player.setData(returnPoint.get(), ReturnPoint.NONE);
        ServerLevel target = point.present() ? player.level().getServer().getLevel(point.dimension()) : null;
        if (target == null) {
            player.teleport(player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING));
            return;
        }
        player.teleport(new TeleportTransition(target, point.pos(), Vec3.ZERO, point.yaw(), 0.0F, TeleportTransition.PLAY_PORTAL_SOUND));
    }

    // The run is won (once): COMPLETE, the entrance due to be reset, then onComplete
    public void complete(ServerLevel level, R run, @Nullable Entity cause)
    {
        if (run.state == DungeonRun.State.COMPLETE || run.state == DungeonRun.State.CLOSED) return;
        DungeonData<R> data = data(level.getServer());
        data.setState(run, DungeonRun.State.COMPLETE);
        if (run.entrance != null) data.requestReset(run.entrance);
        onComplete(level, data, run, cause);
    }

    public List<ServerPlayer> playersIn(ServerLevel level, DungeonRun run)
    {
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer player : level.players()) if (slotAt(player.blockPosition()) == run.slot) inside.add(player);
        return inside;
    }

    // Everything the run built (its rooms with their walls), or null if nothing was
    public @Nullable AABB builtBox(DungeonRun run)
    {
        return LiveTemplates.around(run.interiors, 2);
    }

    public void close(ServerLevel level, R run)
    {
        data(level.getServer()).setState(run, DungeonRun.State.CLOSED);
        run.boss = null;
        AABB built = builtBox(run);
        if (built != null) for (Entity entity : level.getEntitiesOfClass(Entity.class, built, entity -> !(entity instanceof Player))) entity.discard();
        onClosed(level, run);
    }

    // ---- events (Dungeons hands them to the dungeon they happen in) ----

    void respawnPosition(PlayerRespawnPositionEvent event, ServerPlayer player)
    {
        ReturnPoint point = player.getData(returnPoint.get());
        ServerLevel target = point.present() ? player.level().getServer().getLevel(point.dimension()) : null;
        if (target == null) return;
        event.setTeleportTransition(new TeleportTransition(target, point.pos(), Vec3.ZERO, point.yaw(), 0.0F, TeleportTransition.DO_NOTHING));
    }

    void death(ServerLevel level, LivingEntity entity)
    {
        if (entity instanceof ServerPlayer player) {
            if (keepsInventory()) keep(player);
            return;
        }
        onDeath(level, data(level.getServer()).at(entity.blockPosition()), entity);
    }

    private void keep(ServerPlayer player)
    {
        Inventory inventory = player.getInventory();
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) items.add(inventory.getItem(slot).copy());
        player.setData(kept.get(), new KeptInventory(items, player.experienceLevel, player.experienceProgress, player.totalExperience));
        // Nothing left to drop
        inventory.clearContent();
        player.experienceLevel = 0;
        player.experienceProgress = 0.0F;
        player.totalExperience = 0;
    }

    // A player respawning: what they kept, if this dungeon kept anything for them
    void restore(Player original, Player player)
    {
        KeptInventory things = original.getData(kept.get());
        if (things.isEmpty()) return;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < things.items().size() && slot < inventory.getContainerSize(); slot++) inventory.setItem(slot, things.items().get(slot).copy());
        player.experienceLevel = things.level();
        player.experienceProgress = things.progress();
        player.totalExperience = things.total();
        player.setData(kept.get(), KeptInventory.NONE);
    }

    void logIn(ServerPlayer player)
    {
        R run = data(player.level().getServer()).at(player.blockPosition());
        ReturnPoint point = player.getData(returnPoint.get());
        if (run == null || run.state == DungeonRun.State.CLOSED || !point.present() || point.run() != run.run) leave(player);
    }

    void tick(ServerLevel level)
    {
        if (level.getGameTime() % 20 != 0) return;
        DungeonData<R> data = data(level.getServer());
        long now = level.getGameTime();
        for (R run : data.active()) {
            List<ServerPlayer> inside = playersIn(level, run);
            if (!inside.isEmpty()) {
                run.lastOccupied = now;
                data.setDirty();
            } else if (now - run.lastOccupied > closeAfter()) {
                close(level, run);
                continue;
            }
            upkeep(level, data, run, inside);
            if (run.state == DungeonRun.State.OPEN && run.arena != null) {
                for (ServerPlayer player : inside) {
                    if (run.arena.isInside(player.blockPosition())) {
                        wake(level, data, run, inside);
                        break;
                    }
                }
            } else if (run.state == DungeonRun.State.BOSS && !inside.isEmpty()) {
                // Its boss went missing without dying (taken away by a command): it wakes again for the next visitor
                Entity boss = run.boss == null ? null : level.getEntity(run.boss);
                if (boss == null || !boss.isAlive()) data.setState(run, DungeonRun.State.OPEN);
            }
        }
    }

    private void wake(ServerLevel level, DungeonData<R> data, R run, List<ServerPlayer> inside)
    {
        Entity boss = spawnBoss(level, run);
        if (boss == null) return;
        boss.addTag(runTag(run));
        if (!level.addFreshEntity(boss)) return;
        run.boss = boss.getUUID();
        data.setState(run, DungeonRun.State.BOSS);
        onBossWoke(level, run, boss, inside);
    }

    void entityJoin(EntityJoinLevelEvent event, ServerLevel level, Entity entity)
    {
        R run = data(level.getServer()).at(entity.blockPosition());
        if (run == null || run.state == DungeonRun.State.CLOSED) {
            event.setCanceled(true);
            return;
        }
        for (String tag : entity.entityTags()) {
            if (tag.startsWith(runTag) && !tag.equals(runTag(run))) {
                event.setCanceled(true);
                return;
            }
        }
    }

    void breakBlock(BreakBlockEvent event, ServerLevel level, Player player)
    {
        if (player.getAbilities().instabuild) return;
        BlockPos pos = event.getPos();
        DungeonData<R> data = data(level.getServer());
        R run = data.at(pos);
        // Their own block: as anywhere
        if (run != null && run.placed.remove(pos.asLong())) {
            data.setDirty();
            return;
        }
        event.setCanceled(true);
        if (run == null || run.isShell(pos) || !breakInside(level, player, run, pos)) player.sendOverlayMessage(unbreakableMessage());
    }

    void place(BlockEvent.EntityPlaceEvent event, ServerLevel level)
    {
        DungeonData<R> data = data(level.getServer());
        R run = data.at(event.getPos());
        if (run != null && run.placed.add(event.getPos().asLong())) data.setDirty();
    }
}
