package com.peruna.perunamod.realm;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

/** Carves a face into the trunk of a cut-down sacred oak. */
final class CarvedFaceDecorator extends TreeDecorator {
    static final CarvedFaceDecorator INSTANCE = new CarvedFaceDecorator();

    @Override
    protected TreeDecoratorType<?> type() {
        return SacredOak.CARVED_FACE.get();
    }

    @Override
    public void place(Context context) {
        // logs are sorted from the ground up, so this is the third or fourth block of the trunk: high, but in reach
        int height = 2 + context.random().nextInt(2);
        if (context.logs().size() <= height) return;
        context.setBlock(context.logs().get(height), SacredOak.CARVED.get().defaultBlockState()
                .setValue(CarvedOakBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(context.random())));
    }
}
