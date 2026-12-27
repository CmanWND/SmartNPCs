package de.smarternpcs.minecraft;

import de.smarternpcs.core.Pos;
import de.smarternpcs.core.WorldPort;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Übersetzt die Anfragen der Logik in echte Weltzugriffe. Nur auf dem Server. */
final class LevelWorld implements WorldPort {
    private final ServerLevel level;
    private final Villager villager;

    LevelWorld(ServerLevel level, Villager villager) {
        this.level = level;
        this.villager = villager;
    }

    static BlockPos toBlock(Pos pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }

    static Pos toPos(BlockPos pos) {
        return new Pos(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public boolean isLoaded(Pos pos) {
        return level.hasChunkAt(toBlock(pos));
    }

    @Override
    public Optional<String> logAt(Pos pos) {
        BlockState state = level.getBlockState(toBlock(pos));
        return state.is(BlockTags.LOGS)
                ? Optional.of(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString())
                : Optional.empty();
    }

    @Override
    public boolean isNaturalLeaf(Pos pos) {
        BlockState state = level.getBlockState(toBlock(pos));
        return state.is(BlockTags.LEAVES)
                && state.hasProperty(LeavesBlock.PERSISTENT)
                && !state.getValue(LeavesBlock.PERSISTENT);
    }

    @Override
    public boolean breakLog(Pos pos) {
        // Ohne Drops: der Stamm landet direkt im Inventar des NPCs.
        return logAt(pos).isPresent() && level.destroyBlock(toBlock(pos), false);
    }

    @Override
    public void walkTo(Pos pos) {
        villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(toBlock(pos), 0.6F, 2));
    }

    @Override
    public int deposit(Pos storage, String itemId, int count) {
        if (!isLoaded(storage) || !(level.getBlockEntity(toBlock(storage)) instanceof Container chest)) {
            return 0;
        }
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
        int left = count;
        for (int slot = 0; slot < chest.getContainerSize() && left > 0; slot++) {
            ItemStack stack = chest.getItem(slot);
            if (stack.isEmpty()) {
                ItemStack added = new ItemStack(item);
                int moved = Math.min(left, added.getMaxStackSize());
                added.setCount(moved);
                chest.setItem(slot, added);
                left -= moved;
            } else if (ItemStack.isSameItemSameComponents(stack, new ItemStack(item))) {
                int moved = Math.min(left, stack.getMaxStackSize() - stack.getCount());
                stack.grow(moved);
                left -= moved;
            }
        }
        chest.setChanged();
        return count - left;
    }

    @Override
    public boolean takeOne(Pos storage, String itemId) {
        if (!isLoaded(storage) || !(level.getBlockEntity(toBlock(storage)) instanceof Container chest)) {
            return false;
        }
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (!stack.isEmpty() && stack.getItem() == item) {
                stack.shrink(1);
                chest.setChanged();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean plant(Pos pos, String saplingId) {
        BlockPos target = toBlock(pos);
        BlockState sapling = BuiltInRegistries.BLOCK.getValue(Identifier.parse(saplingId)).defaultBlockState();
        if (!level.getBlockState(target).isAir() || !sapling.canSurvive(level, target)) {
            return false;
        }
        return level.setBlockAndUpdate(target, sapling);
    }
}
