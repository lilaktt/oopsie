//#if MC < 26.3
package net.lilaktt.oopsie.mixin;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(AxeItem.class)
public interface AxeAccessor {
    @Accessor("STRIPPABLES")
    static Map<Block, Block> oopsie$strippables() {
        throw new AssertionError();
    }
}
//#endif
