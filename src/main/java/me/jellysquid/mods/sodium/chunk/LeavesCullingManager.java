package me.jellysquid.mods.sodium.chunk;

import me.jellysquid.mods.sodium.config.SodiumConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;

public class LeavesCullingManager {

    public static boolean shouldRenderLeafSide(IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (!SodiumConfig.useCullLeaves || world == null || pos == null || side == null) {
            return true;
        }

        int nx = pos.getX() + side.getFrontOffsetX();
        int ny = pos.getY() + side.getFrontOffsetY();
        int nz = pos.getZ() + side.getFrontOffsetZ();
        net.minecraft.util.BlockPos.MutableBlockPos pooled = me.jellysquid.mods.sodium.render.MemoryOptimizer.getPooledPos(nx, ny, nz);
        IBlockState neighborState = world.getBlockState(pooled);
        Block neighborBlock = neighborState.getBlock();

        // If the neighbor is also a leaf block, cull the inner face!
        if (neighborBlock instanceof BlockLeaves) {
            return false;
        }

        // If neighbor is fully opaque cube, cull the face
        if (neighborBlock.isOpaqueCube()) {
            return false;
        }

        return true;
    }
}
