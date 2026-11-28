package com.mowmaster.mowlib.vault;

import com.mowmaster.mowlib.blockentity.CBSyncedBlockEntity;
import com.mowmaster.mowlib.display.ISpinningItemHolder;
import com.mowmaster.mowlib.loot.TieredLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// A key vault, like a trial vault. Its phase is its block's VaultPhase.PROPERTY (the block adds it to its state, and
// HORIZONTAL_FACING for its front, unless facing() is overridden):
//   INACTIVE / ACTIVE   twice a second, looks for a player within range() who hasn't opened it yet (creative ones too, as
//                       a vanilla vault); ACTIVE while there is one, showing a glimpse of its loot (a new one each second)
//   UNLOCKING           a key went in (tryUnlock): unlockTicks() later it starts giving out the loot
//   EJECTING            one thing every ejectEvery() ticks, out of its front, the next one turning inside; then it rests
// A key it takes (opens) opens it for one player, once: it remembers who opened it, until reset. The loot is rolled as
// the key goes in (rollLoot) and the rare finds told to everyone (announce). What turns inside is drawn by MowLib's
// SpinningItemRenderer (ISpinningItemHolder; register it for the block entity type); it's synced with the rest.
// The block calls tryUnlock from useItemOn (server side) and ticks it on the server (serverTick).
// Saved as rewarded, to_eject, display, next_step.
public abstract class KeyVaultBlockEntity extends CBSyncedBlockEntity implements ISpinningItemHolder
{
    private final Set<UUID> rewarded = new HashSet<>();
    private final List<ItemStack> toEject = new ArrayList<>();
    private ItemStack display = ItemStack.EMPTY;
    private long nextStep;

    protected KeyVaultBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state)
    {
        super(type, pos, state);
    }

    // ---- what the mod gives ----

    // Whether this is a key for this vault (anything else does nothing)
    protected abstract boolean isKey(ItemStack stack);

    // Whether this key opens this vault (a key of the wrong kind: wrongKey)
    protected boolean opens(ItemStack key)
    {
        return true;
    }

    protected void wrongKey(ServerLevel level, Player player, ItemStack key)
    {
        player.sendOverlayMessage(Component.translatable("mowlib.vault.wrong_key"));
    }

    // The loot for this player, in the order it comes out (at: just outside its front)
    protected abstract List<TieredLoot.Reward> rollLoot(ServerLevel level, Player player, ItemStack key, Vec3 at);

    // Tells others about it (nothing by default; e.g. TieredLoot.announce)
    protected void announce(ServerLevel level, Player player, List<TieredLoot.Reward> loot) {}

    // Something it might hold, one of it: what turns inside while someone who can open it is near
    protected abstract ItemStack glimpse(RandomSource random);

    // An effect at a point (a key going in, something coming out): nothing by default
    protected void effect(ServerLevel level, Vec3 at, int count, double spread) {}

    protected double range()
    {
        return 4.5;
    }

    protected int unlockTicks()
    {
        return 14;
    }

    protected int ejectEvery()
    {
        return 10;
    }

    protected Direction facing()
    {
        BlockState state = getBlockState();
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
    }

    // ---- the vault ----

    public VaultPhase phase()
    {
        return getBlockState().getValue(VaultPhase.PROPERTY);
    }

    @Override
    public ItemStack getDisplayedItem()
    {
        return display;
    }

    @Override
    public float getSpinSpeed()
    {
        return phase() == VaultPhase.ACTIVE ? 3.0F : 10.0F;
    }

    // Everyone may open it again
    public void reset()
    {
        if (rewarded.isEmpty()) return;
        rewarded.clear();
        sync();
    }

    public boolean hasOpened(Player player)
    {
        return rewarded.contains(player.getUUID());
    }

    public void serverTick(ServerLevel level, BlockState state)
    {
        long now = level.getGameTime();
        switch (state.getValue(VaultPhase.PROPERTY)) {
            case INACTIVE, ACTIVE -> {
                if (now % 10 != 0) return;
                boolean someone = someoneCanOpen(level);
                if (someone != (state.getValue(VaultPhase.PROPERTY) == VaultPhase.ACTIVE)) {
                    setPhase(level, someone ? VaultPhase.ACTIVE : VaultPhase.INACTIVE);
                    sound(level, someone ? SoundEvents.VAULT_ACTIVATE : SoundEvents.VAULT_DEACTIVATE);
                }
                if (someone && now % 20 == 0) {
                    display = glimpse(level.getRandom());
                    sync();
                } else if (!someone && !display.isEmpty()) {
                    display = ItemStack.EMPTY;
                    sync();
                }
            }
            case UNLOCKING -> {
                if (now < nextStep) return;
                nextStep = now + ejectEvery();
                setPhase(level, VaultPhase.EJECTING);
                sound(level, SoundEvents.VAULT_OPEN_SHUTTER);
            }
            case EJECTING -> {
                if (now < nextStep) return;
                if (toEject.isEmpty()) {
                    display = ItemStack.EMPTY;
                    setPhase(level, VaultPhase.INACTIVE);
                    sound(level, SoundEvents.VAULT_CLOSE_SHUTTER);
                    sync();
                    return;
                }
                eject(level, toEject.remove(0));
                display = toEject.isEmpty() ? ItemStack.EMPTY : toEject.get(0).copyWithCount(1);
                nextStep = now + ejectEvery();
                sync();
            }
        }
    }

    // A player near enough who hasn't opened it yet
    private boolean someoneCanOpen(ServerLevel level)
    {
        Vec3 centre = Vec3.atCenterOf(worldPosition);
        double range = range();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive() || rewarded.contains(player.getUUID())) continue;
            if (player.distanceToSqr(centre) <= range * range) return true;
        }
        return false;
    }

    // A player puts a key in: it opens if it's a key that opens this vault, the player hasn't opened it before, and it
    // isn't busy giving out someone's loot. The key is used up and the loot rolled now.
    public void tryUnlock(ServerLevel level, Player player, ItemStack key)
    {
        if (!isKey(key)) return;
        VaultPhase phase = phase();
        if (phase.lit() && phase != VaultPhase.ACTIVE) {
            sound(level, SoundEvents.VAULT_INSERT_ITEM_FAIL);
            return;
        }
        if (!opens(key)) {
            wrongKey(level, player, key);
            sound(level, SoundEvents.VAULT_INSERT_ITEM_FAIL);
            return;
        }
        if (rewarded.contains(player.getUUID())) {
            player.sendOverlayMessage(Component.translatable("mowlib.vault.opened"));
            sound(level, SoundEvents.VAULT_REJECT_REWARDED_PLAYER);
            return;
        }
        Vec3 front = front();
        List<TieredLoot.Reward> loot = rollLoot(level, player, key, front);
        toEject.clear();
        for (TieredLoot.Reward reward : loot) if (!reward.stack().isEmpty()) toEject.add(reward.stack().copy());
        if (toEject.isEmpty()) {
            sound(level, SoundEvents.VAULT_INSERT_ITEM_FAIL);
            return;
        }
        key.consume(1, player);
        rewarded.add(player.getUUID());
        announce(level, player, loot);
        display = toEject.get(0).copyWithCount(1);
        nextStep = level.getGameTime() + unlockTicks();
        setPhase(level, VaultPhase.UNLOCKING);
        sound(level, SoundEvents.VAULT_INSERT_ITEM);
        effect(level, front, 16, 0.25);
        sync();
    }

    // Just outside the middle of its front
    protected Vec3 front()
    {
        Direction facing = facing();
        return Vec3.atCenterOf(worldPosition).add(facing.getStepX() * 0.7, -0.1, facing.getStepZ() * 0.7);
    }

    // One thing out of its front, tossed gently forward
    private void eject(ServerLevel level, ItemStack stack)
    {
        RandomSource random = level.getRandom();
        Direction facing = facing();
        Vec3 at = front();
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack);
        item.setDeltaMovement(facing.getStepX() * 0.12 + (random.nextDouble() - 0.5) * 0.06, 0.2 + random.nextDouble() * 0.05,
                facing.getStepZ() * 0.12 + (random.nextDouble() - 0.5) * 0.06);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        sound(level, SoundEvents.VAULT_EJECT_ITEM);
        effect(level, at, 8, 0.15);
    }

    protected void sound(ServerLevel level, SoundEvent sound)
    {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    protected void setPhase(ServerLevel level, VaultPhase phase)
    {
        BlockState blockState = getBlockState();
        if (blockState.getValue(VaultPhase.PROPERTY) != phase) level.setBlock(worldPosition, blockState.setValue(VaultPhase.PROPERTY, phase), Block.UPDATE_ALL);
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output)
    {
        super.saveAdditional(output);
        output.store("rewarded", UUIDUtil.CODEC.listOf(), List.copyOf(rewarded));
        output.store("to_eject", ItemStack.CODEC.listOf(), List.copyOf(toEject));
        if (!display.isEmpty()) output.store("display", ItemStack.OPTIONAL_CODEC, display);
        output.putLong("next_step", nextStep);
    }

    @Override
    protected void loadAdditional(ValueInput input)
    {
        super.loadAdditional(input);
        rewarded.clear();
        input.read("rewarded", UUIDUtil.CODEC.listOf()).ifPresent(rewarded::addAll);
        toEject.clear();
        input.read("to_eject", ItemStack.CODEC.listOf()).ifPresent(toEject::addAll);
        display = input.read("display", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        nextStep = input.getLongOr("next_step", 0L);
    }
}
