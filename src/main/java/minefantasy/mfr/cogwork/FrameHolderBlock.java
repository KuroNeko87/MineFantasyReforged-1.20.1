/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.cogwork;

import minefantasy.mfr.init.MFRBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The frame holder (1.12.2 BlockFrameHolder): a frame fitted with a pulley. Cogwork blocks stacked under it are
 * built into a suit, and a suit standing beneath it can have plating bolted on or taken off. Breaking it gives a
 * frame back.
 */
public class FrameHolderBlock extends Block {

	private static final VoxelShape SHAPE = Block.box(0, 4, 0, 16, 12, 16);

	public FrameHolderBlock(Properties properties)
	{
		super(properties);
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return SHAPE;
	}

	/** Breaking it drops a frame (1.12.2 dropped FRAME_BLOCK) */
	@Override
	public net.minecraft.world.item.ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state)
	{
		return new net.minecraft.world.item.ItemStack(MFRBlocks.FRAME_BLOCK.get());
	}
}
