package com.peruna.perunamod.util;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;

/** For GameTests that reach past the one block they are given: that block is at a random place, often right beside a chunk that isn't loaded. */
public final class TestLand {
    /** Runs the test once the chunks around it are loaded, lit and awake. */
    public static Consumer<GameTestHelper> around(Consumer<GameTestHelper> test) {
        return helper -> {
            var middle = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) helper.getLevel().setChunkForced(middle.x + x, middle.z + z, true);
            helper.runAfterDelay(20, () -> test.accept(helper));
        };
    }

    private TestLand() {}
}
