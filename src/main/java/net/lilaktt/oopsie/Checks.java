package net.lilaktt.oopsie;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
//#if MC >= 26.3
import net.minecraft.core.component.BlockTransformer;
//#endif
//#if MC >= 1.20.5
import net.minecraft.core.component.DataComponents;
//#else
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
//#endif
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
//#if MC >= 26.3
import net.minecraft.util.RandomSource;
//#else
import net.lilaktt.oopsie.mixin.AxeAccessor;
import net.lilaktt.oopsie.mixin.ShovelAccessor;
import net.minecraft.core.Direction;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.block.WeatheringCopper;
//#endif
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
//#if MC >= 1.20.5
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
//#endif
//#if MC < 1.21
import net.minecraft.world.item.enchantment.EnchantmentHelper;
//#endif
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
//#if MC >= 1.21.9
import net.minecraft.world.level.block.CopperGolemStatueBlock;
//#endif
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Set;
import java.util.UUID;

public final class Checks {
    private static final Set<String> NEVER_DROPS = Set.of("minecraft:budding_amethyst", "minecraft:spawner", "minecraft:trial_spawner",
            "minecraft:vault", "minecraft:suspicious_sand", "minecraft:suspicious_gravel", "minecraft:reinforced_deepslate");
    private static final Set<String> SILK_TOUCH = Set.of("minecraft:ender_chest", "minecraft:bee_nest", "minecraft:sculk_sensor",
            "minecraft:calibrated_sculk_sensor", "minecraft:sculk_shrieker", "minecraft:sculk_catalyst");

    private Checks() {
    }

    private static boolean idle(Player player) {
        return player == null || player.isSpectator() || player.getAbilities().instabuild;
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
        if (config.on(Guard.PETS) && entity instanceof OwnableEntity pet && player.getUUID().equals(owner(pet))) {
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

    private static UUID owner(OwnableEntity pet) {
        //#if MC >= 1.21.5
        return pet.getOwnerReference() == null ? null : pet.getOwnerReference().getUUID();
        //#else
        return pet.getOwnerUUID();
        //#endif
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
        if (config.on(Guard.NEVER_DROPS) && NEVER_DROPS.contains(blockId(state))) {
            return Guard.NEVER_DROPS;
        }
        if (config.on(Guard.SILK_TOUCH) && SILK_TOUCH.contains(blockId(state)) && !hasSilkTouch(player.getMainHandItem())) {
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
        //#if MC >= 1.21
        for (Holder<?> enchantment : stack.getEnchantments().keySet()) {
            if (enchantment.unwrapKey().map(Enchantments.SILK_TOUCH::equals).orElse(false)) {
                return true;
            }
        }
        return false;
        //#else
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, stack) > 0;
        //#endif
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
        if (hand == InteractionHand.MAIN_HAND && !sneaking) {
            if (player.getOffhandItem().getItem() instanceof BlockItem) {
                return InteractionResult.PASS;
            }
            if (tool == Guard.AXE && raisesShield(player.getOffhandItem())) {
                return null;
            }
        }
        return Gate.allow(tool, "", state.getBlock().getName(), mc.options.keyUse) ? null : InteractionResult.PASS;
    }

    private static boolean raisesShield(ItemStack offhand) {
        //#if MC >= 1.21.5
        return offhand.has(DataComponents.BLOCKS_ATTACKS);
        //#elseif MC >= 1.21
        return offhand.is(Items.SHIELD);
        //#else
        return false;
        //#endif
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
                //#if MC >= 1.21.9
                || block instanceof CopperGolemStatueBlock
                //#endif
                ;
    }

    private static boolean transforms(Level level, ItemStack held, BlockHitResult hit) {
        //#if MC >= 26.3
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
        //#else
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (held.getItem() instanceof AxeItem) {
            return AxeAccessor.oopsie$strippables().containsKey(state.getBlock())
                    || WeatheringCopper.getPrevious(state).isPresent()
                    || HoneycombItem.WAX_OFF_BY_BLOCK.get().containsKey(state.getBlock());
        }
        return held.getItem() instanceof ShovelItem && hit.getDirection() != Direction.DOWN
                && level.getBlockState(pos.above()).isAir()
                && ShovelAccessor.oopsie$flattenables().containsKey(state.getBlock());
        //#endif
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
        String target = BuiltInRegistries.ITEM.getKey(stack.getItem()) + "#" + dataHash(stack);
        return Gate.allow(Guard.VALUABLES, target, stack.getHoverName(), Minecraft.getInstance().options.keyDrop);
    }

    private static int dataHash(ItemStack stack) {
        //#if MC >= 1.20.5
        return stack.getComponents().hashCode();
        //#else
        return String.valueOf(stack.getTag()).hashCode();
        //#endif
    }

    private static boolean named(ItemStack stack) {
        //#if MC >= 1.20.5
        return stack.has(DataComponents.CUSTOM_NAME);
        //#else
        return stack.hasCustomHoverName();
        //#endif
    }

    public static boolean valuable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.isEnchanted() || named(stack) || stack.getRarity() != Rarity.COMMON) {
            return true;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (stack.isDamageableItem() && (path.startsWith("netherite_") || path.startsWith("diamond_"))) {
            return true;
        }
        //#if MC >= 1.20.5
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null && container.nonEmptyItems().iterator().hasNext()) {
            return true;
        }
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return bundle != null && !bundle.isEmpty();
        //#else
        CompoundTag data = BlockItem.getBlockEntityData(stack);
        return hasItems(data) || hasItems(stack.getTag());
        //#endif
    }

    //#if MC < 1.20.5
    private static boolean hasItems(CompoundTag tag) {
        return tag != null && !tag.getList("Items", Tag.TAG_COMPOUND).isEmpty();
    }
    //#endif

    private static String blockId(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }
}
