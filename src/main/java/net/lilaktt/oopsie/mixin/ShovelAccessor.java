//#if MC < 26.3
package net.lilaktt.oopsie.mixin;

import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(ShovelItem.class)
public interface ShovelAccessor {
    @Accessor("FLATTENABLES")
    static Map<Block, BlockState> oopsie$flattenables() {
        throw new AssertionError();
    }
}
//#endif
