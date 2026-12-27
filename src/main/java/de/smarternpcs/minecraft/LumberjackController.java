package de.smarternpcs.minecraft;

import de.smarternpcs.core.LumberjackBrain;
import de.smarternpcs.core.Pos;
import de.smarternpcs.core.SettlerState;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public final class LumberjackController {
    private static final String KEY = "smarternpcs.lumberjack";
    private static final int INTERVAL_TICKS = 10;
    private static final int CHEST_RADIUS = 8;

    private final Map<UUID, LumberjackBrain> brains = new HashMap<>();
    private final Map<UUID, SettlerState> states = new HashMap<>();
    private final Map<ServerLevel, Set<Pos>> claims = new HashMap<>();

    /** Schleichen + Rechtsklick: mit Axt anstellen, mit leerer Hand Status abfragen. */
    public void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getTarget() instanceof Villager villager)
                || !(event.getEntity() instanceof ServerPlayer player)
                || !player.isSecondaryUseActive()
                || !(villager.level() instanceof ServerLevel level)
                || villager.isBaby()) {
            return;
        }
        ItemStack held = event.getItemStack();
        boolean employed = villager.getPersistentData().getString(KEY).isPresent();
        if (held.is(ItemTags.AXES) && !employed) {
            assign(level, villager, player);
        } else if (held.isEmpty() && employed) {
            report(villager, player);
        } else {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private void assign(ServerLevel level, Villager villager, ServerPlayer player) {
        BlockPos home = villager.blockPosition();
        BlockPos chest = findChest(level, home);
        if (chest == null) {
            player.sendSystemMessage(Component.literal("Stell mir eine Truhe oder ein Fass in die Nähe (" + CHEST_RADIUS + " Blöcke)."));
            return;
        }
        SettlerState state = new SettlerState(LevelWorld.toPos(home), LevelWorld.toPos(chest));
        villager.getPersistentData().putString(KEY, state.encode());
        villager.setPersistenceRequired();
        player.sendSystemMessage(Component.literal("Ich arbeite ab jetzt als Holzfäller."));
    }

    private void report(Villager villager, ServerPlayer player) {
        LumberjackBrain brain = brains.get(villager.getUUID());
        SettlerState state = states.get(villager.getUUID());
        if (brain == null || state == null) {
            player.sendSystemMessage(Component.literal("Ich fange gleich an."));
            return;
        }
        String doing = switch (brain.activity()) {
            case SEARCHING -> "Ich suche einen Baum.";
            case WALKING_TO_TREE -> "Ich gehe zu einem Baum.";
            case CHOPPING -> "Ich fälle gerade einen Baum.";
            case RETURNING -> "Ich bringe Holz zum Lager.";
            case STORAGE_FULL -> "Das Lager ist voll oder fehlt.";
        };
        player.sendSystemMessage(Component.literal(doing + " Ich trage " + state.carriedTotal() + " Items."));
    }

    private static BlockPos findChest(ServerLevel level, BlockPos center) {
        BlockPos best = null;
        for (int dx = -CHEST_RADIUS; dx <= CHEST_RADIUS; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -CHEST_RADIUS; dz <= CHEST_RADIUS; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.hasChunkAt(pos)) {
                        continue;
                    }
                    BlockEntity entity = level.getBlockEntity(pos);
                    if ((entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity)
                            && (best == null || pos.distSqr(center) < best.distSqr(center))) {
                        best = pos;
                    }
                }
            }
        }
        return best;
    }

    public void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Villager villager)
                || !(villager.level() instanceof ServerLevel level)
                || (villager.tickCount + villager.getId()) % INTERVAL_TICKS != 0
                || villager.isSleeping() || villager.isTrading()) {
            return;
        }
        String saved = villager.getPersistentData().getString(KEY).orElse(null);
        if (saved == null) {
            return;
        }
        UUID id = villager.getUUID();
        SettlerState state = states.computeIfAbsent(id, key -> SettlerState.decode(saved));
        LumberjackBrain brain = brains.computeIfAbsent(id,
                key -> new LumberjackBrain(state, claims.computeIfAbsent(level, l -> new HashSet<>())));
        brain.step(LevelWorld.toPos(villager.blockPosition()), new LevelWorld(level, villager));
        villager.getPersistentData().putString(KEY, state.encode());
    }

    public void onLeave(EntityLeaveLevelEvent event) {
        LumberjackBrain brain = brains.remove(event.getEntity().getUUID());
        if (brain != null) {
            brain.release();
        }
        states.remove(event.getEntity().getUUID());
    }

    /** Getragene Items fallen beim Tod zu Boden, damit nichts verschwindet. */
    public void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Villager villager) || !(villager.level() instanceof ServerLevel level)) {
            return;
        }
        villager.getPersistentData().getString(KEY).ifPresent(saved -> SettlerState.decode(saved).carried
                .forEach((item, count) -> Block.popResource(level, villager.blockPosition(),
                        new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item)), count))));
        villager.getPersistentData().remove(KEY);
    }

    public void onServerStopped(ServerStoppedEvent event) {
        brains.clear();
        states.clear();
        claims.clear();
    }
}
