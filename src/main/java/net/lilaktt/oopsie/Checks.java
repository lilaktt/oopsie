package net.lilaktt.oopsie;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CopperGolemStatueBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Set;

public final class Checks {
    private static final Set<Block> NEVER_DROPS = Set.of(Blocks.BUDDING_AMETHYST, Blocks.SPAWNER, Blocks.TRIAL_SPAWNER,
            Blocks.VAULT, Blocks.SUSPICIOUS_SAND, Blocks.SUSPICIOUS_GRAVEL, Blocks.REINFORCED_DEEPSLATE);
    private static final Set<Block> SILK_TOUCH = Set.of(Blocks.ENDER_CHEST, Blocks.BEE_NEST, Blocks.SCULK_SENSOR,
            Blocks.CALIBRATED_SCULK_SENSOR, Blocks.SCULK_SHRIEKER, Blocks.SCULK_CATALYST);

    private Checks() {
    }

    private static boolean idle(Player player) {
        return player == null || player.isSpectator() || player.hasInfiniteMaterials();
    }

    public static boolean allowAttack(Minecraft mc) {
        HitResult hit = mc.hitResult;
        if (hit == null || idle(mc.player)) {
            return true;
        }
        if (hit instanceof EntityHitResult entityHit) {
            return allowHit(mc, entityHit.getEntity());
        }
        return allowMining(mc);
    }

    private static boolean allowHit(Minecraft mc, Entity entity) {
        Guard guard = guardOf(mc.player, entity);
        return guard == null || Gate.allow(guard, entity.getStringUUID(), entity.getDisplayName(), mc.options.keyAttack);
    }

    public static Guard guardOf(Player player, Entity entity) {
        Config config = Config.get();
        if (config.on(Guard.PETS) && entity instanceof OwnableEntity pet && pet.getOwnerReference() != null
                && pet.getOwnerReference().getUUID().equals(player.getUUID())) {
            return Guard.PETS;
        }
        if (config.on(Guard.VILLAGERS) && !(entity instanceof Enemy)
                && (entity instanceof AbstractVillager || entity instanceof AbstractGolem)) {
            return Guard.VILLAGERS;
        }
        if (config.on(Guard.DECORATIONS) && (entity instanceof HangingEntity || entity instanceof ArmorStand)) {
            return Guard.DECORATIONS;
        }
        if (config.on(Guard.NAMED) && entity.hasCustomName() && !(entity instanceof Enemy) && !(entity instanceof Player)) {
            return Guard.NAMED;
        }
        return null;
    }

    public static boolean allowMining(Minecraft mc) {
        if (idle(mc.player) || mc.level == null || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            return true;
        }
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        Guard guard = guardOf(mc.player, state);
        return guard == null || Gate.allow(guard, blockId(state), state.getBlock().getName(), mc.options.keyAttack);
    }

    public static Guard guardOf(Player player, BlockState state) {
        Config config = Config.get();
        if (config.on(Guard.NEVER_DROPS) && NEVER_DROPS.contains(state.getBlock())) {
            return Guard.NEVER_DROPS;
        }
        if (config.on(Guard.SILK_TOUCH) && SILK_TOUCH.contains(state.getBlock()) && !hasSilkTouch(player.getMainHandItem())) {
            return Guard.SILK_TOUCH;
        }
        if (config.on(Guard.WRONG_TOOL) && state.requiresCorrectToolForDrops() && worthKeeping(state)
                && !player.hasCorrectToolForDrops(state)) {
            return Guard.WRONG_TOOL;
        }
        return null;
    }

    private static boolean worthKeeping(BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return path.endsWith("_ore") || path.endsWith("_ores") || path.startsWith("raw_") && path.endsWith("_block")
                || state.is(Blocks.ANCIENT_DEBRIS) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN)
                || state.is(Blocks.DIAMOND_BLOCK) || state.is(Blocks.EMERALD_BLOCK) || state.is(Blocks.GOLD_BLOCK)
                || state.is(Blocks.NETHERITE_BLOCK);
    }

    private static boolean hasSilkTouch(ItemStack stack) {
        for (Holder<?> enchantment : stack.getEnchantments().keySet()) {
            if (enchantment.unwrapKey().map(Enchantments.SILK_TOUCH::equals).orElse(false)) {
                return true;
            }
        }
        return false;
    }

    public static InteractionResult useOn(LocalPlayer player, InteractionHand hand, BlockHitResult hit) {
        Minecraft mc = Minecraft.getInstance();
        if (idle(player) || mc.level == null) {
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        ItemStack held = player.getItemInHand(hand);
        boolean sneaking = player.isSecondaryUseActive();

        if (!sneaking || player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()) {
            if (explodes(mc.level, player, state)
                    && !Gate.allow(Guard.EXPLOSIVE_BED, blockId(state), state.getBlock().getName(), mc.options.keyUse)) {
                return InteractionResult.FAIL;
            }
        }

        Guard tool = held.is(ItemTags.AXES) ? Guard.AXE : held.is(ItemTags.SHOVELS) ? Guard.SHOVEL : null;
        if (tool == null || !Config.get().on(tool) || opens(state) && !sneaking || !transforms(mc.level, held, hit)) {
            return null;
        }
        if (hand == InteractionHand.MAIN_HAND && !sneaking && player.getOffhandItem().getItem() instanceof BlockItem) {
            return InteractionResult.PASS;
        }
        return Gate.allow(tool, "", state.getBlock().getName(), mc.options.keyUse) ? null : InteractionResult.PASS;
    }

    private static boolean explodes(Level level, Player player, BlockState state) {
        if (state.getBlock() instanceof BedBlock) {
            return level.dimension() == Level.NETHER || level.dimension() == Level.END;
        }
        if (state.getBlock() instanceof RespawnAnchorBlock && level.dimension() != Level.NETHER) {
            int charge = state.getValue(RespawnAnchorBlock.CHARGE);
            boolean charging = charge < 4
                    && (player.getMainHandItem().is(Items.GLOWSTONE) || player.getOffhandItem().is(Items.GLOWSTONE));
            return charge > 0 && !charging;
        }
        return false;
    }

    private static boolean opens(BlockState state) {
        Block block = state.getBlock();
        return block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof ChestBlock
                || block instanceof CopperGolemStatueBlock;
    }

    private static boolean transforms(Level level, ItemStack held, BlockHitResult hit) {
        Holder<BlockTransformer> transformer = held.get(DataComponents.BLOCK_TRANSFORMER);
        if (transformer == null) {
            return false;
        }
        RandomSource random = RandomSource.create(0);
        for (BlockTransformer.BlockTransformData data : transformer.value().transforms()) {
            if (!data.disallowedFaces().contains(hit.getDirection())
                    && data.blockStateProvider().value().getOptionalState(level, random, hit.getBlockPos()) != null) {
                return true;
            }
        }
        return false;
    }

    public static boolean allowUse(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (idle(player) || !held.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return true;
        }
        return Gate.allow(Guard.GOLDEN_APPLE, "", held.getHoverName(), Minecraft.getInstance().options.keyUse);
    }

    public static boolean allowDrop(Player player, ItemStack stack) {
        if (idle(player) || !valuable(stack)) {
            return true;
        }
        String target = BuiltInRegistries.ITEM.getKey(stack.getItem()) + "#" + stack.getComponents().hashCode();
        return Gate.allow(Guard.VALUABLES, target, stack.getHoverName(), Minecraft.getInstance().options.keyDrop);
    }

    public static boolean valuable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.isEnchanted() || stack.has(DataComponents.CUSTOM_NAME) || stack.getRarity() != Rarity.COMMON) {
            return true;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (stack.isDamageableItem() && (path.startsWith("netherite_") || path.startsWith("diamond_"))) {
            return true;
        }
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null && container.nonEmptyItems().iterator().hasNext()) {
            return true;
        }
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return bundle != null && !bundle.isEmpty();
    }

    private static String blockId(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }
}
