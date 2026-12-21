package net.lilaktt.oopsie.test;

//#if FABRIC
import net.fabricmc.api.ClientModInitializer;

public final class TestEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Harness.install();
    }
}
//#elseif NEOFORGE
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = "oopsie_test", dist = Dist.CLIENT)
public final class TestEntry {
    public TestEntry() {
        Harness.install();
    }
}
//#else
import net.minecraftforge.fml.common.Mod;

@Mod("oopsie_test")
public final class TestEntry {
    public TestEntry() {
        Harness.install();
    }
}
//#endif
