package com.mowmaster.mowlib.dungeon;

import com.mowmaster.mowlib.MowLibReferences;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// The registered dungeons (Dungeon), and the game events each one's rules hang on: register yours from the mod
// constructor, Dungeons.register(MyDungeon.INSTANCE).
@EventBusSubscriber(modid = MowLibReferences.MODID)
public final class Dungeons
{
    private static final List<Dungeon<?>> DUNGEONS = new CopyOnWriteArrayList<>();

    private Dungeons() {}

    public static void register(Dungeon<?> dungeon)
    {
        if (!DUNGEONS.contains(dungeon)) DUNGEONS.add(dungeon);
    }

    public static List<Dungeon<?>> all()
    {
        return List.copyOf(DUNGEONS);
    }

    // The dungeon whose dimension this is, if any
    public static @Nullable Dungeon<?> of(Level level)
    {
        for (Dungeon<?> dungeon : DUNGEONS) if (dungeon.is(level)) return dungeon;
        return null;
    }

    @SubscribeEvent
    public static void onRespawnPosition(PlayerRespawnPositionEvent event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Dungeon<?> dungeon = of(player.level());
        if (dungeon != null) dungeon.respawnPosition(event, player);
    }

    // Last, so only a death that happens
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event)
    {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;
        Dungeon<?> dungeon = of(level);
        if (dungeon != null) dungeon.death(level, entity);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event)
    {
        if (!event.isWasDeath()) return;
        for (Dungeon<?> dungeon : DUNGEONS) dungeon.restore(event.getOriginal(), (Player) event.getEntity());
    }

    // Logging in inside a run that's over (or not theirs): back out
    @SubscribeEvent
    public static void onLogIn(PlayerEvent.PlayerLoggedInEvent event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Dungeon<?> dungeon = of(player.level());
        if (dungeon != null) dungeon.logIn(player);
    }

    @SubscribeEvent
    public static void onSetSpawn(PlayerSetSpawnEvent event)
    {
        if (of(event.getEntity().level()) != null) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event)
    {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Dungeon<?> dungeon = of(level);
        if (dungeon != null) dungeon.tick(level);
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event)
    {
        Entity entity = event.getEntity();
        if (entity instanceof Player || !(event.getLevel() instanceof ServerLevel level)) return;
        Dungeon<?> dungeon = of(level);
        if (dungeon != null) dungeon.entityJoin(event, level, entity);
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event)
    {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Dungeon<?> dungeon = of(level);
        if (dungeon != null) dungeon.breakBlock(event, level, event.getPlayer());
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event)
    {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player)) return;
        Dungeon<?> dungeon = of(level);
        if (dungeon != null) dungeon.place(event, level);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event)
    {
        if (of(event.getLevel()) != null) event.getAffectedBlocks().clear();
    }

    @SubscribeEvent
    public static void onPortalSpawn(BlockEvent.PortalSpawnEvent event)
    {
        if (event.getLevel() instanceof Level level && of(level) != null) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onMobGriefing(EntityMobGriefingEvent event)
    {
        if (of(event.getEntity().level()) != null) event.setCanGrief(false);
    }
}
