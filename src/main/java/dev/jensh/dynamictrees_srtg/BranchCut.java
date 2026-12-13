package dev.jensh.dynamictrees_srtg;

import dev.terraintool.block.BranchBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.*;

public final class BranchCut {
    private BranchCut() {}

    public static double scale(BlockState original) {
        if (original == null || !(original.getBlock() instanceof BranchBlock branch)) return 1;
        if (!(branch.getStateDefinition().getProperty("thickness") instanceof IntegerProperty radius)) return 1;
        return original.getValue(radius) / 8.0;
    }

    // SRTG branch models have only bark. Supply the log whose side texture they use.
    public static BlockState timber(BlockState original) {
        if (original == null || !(original.getBlock() instanceof BranchBlock)) return original;
        return switch (BuiltInRegistries.BLOCK.getKey(original.getBlock()).getPath()) {
            case "oak_branch" -> Blocks.OAK_LOG.defaultBlockState();
            case "dark_oak_branch", "pale_oak_branch" -> Blocks.DARK_OAK_LOG.defaultBlockState();
            case "poplar_branch", "acacia_branch" -> Blocks.ACACIA_LOG.defaultBlockState();
            case "birch_branch" -> Blocks.BIRCH_LOG.defaultBlockState();
            case "spruce_branch" -> Blocks.SPRUCE_LOG.defaultBlockState();
            case "cherry_branch" -> Blocks.CHERRY_LOG.defaultBlockState();
            case "jungle_branch" -> Blocks.JUNGLE_LOG.defaultBlockState();
            case "mangrove_branch" -> Blocks.MANGROVE_LOG.defaultBlockState();
            default -> original;
        };
    }

    public static double center(double v,double scale) { return .5+(v-.5)*scale; }

    public static VoxelShape fit(VoxelShape shape,double scale) {
        if(scale==1) return shape;
        var result=Shapes.empty();
        for(var box:shape.toAabbs()) {
            result=Shapes.or(result,Shapes.box(center(box.minX,scale),box.minY,center(box.minZ,scale),
                center(box.maxX,scale),box.maxY,center(box.maxZ,scale)));
        }
        return result;
    }
}
