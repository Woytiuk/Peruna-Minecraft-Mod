package com.peruna.perunamod.realm;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

/** Carves a face into the trunk of every sacred oak, at a player's eye level. */
final class CarvedFaceDecorator extends TreeDecorator {
    static final CarvedFaceDecorator INSTANCE = new CarvedFaceDecorator();

    @Override
    protected TreeDecoratorType<?> type() {
        return SacredOak.CARVED_FACE.get();
    }

    @Override
    public void place(Context context) {
        // logs are sorted from the ground up, so the second one is the second block of the trunk
        if (context.logs().size() < 2) return;
        context.setBlock(context.logs().get(1), SacredOak.CARVED.get().defaultBlockState()
                .setValue(CarvedOakBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(context.random())));
    }
}
