/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.cogwork;

import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A cogwork suit block (1.12.2 BlockCogwork): legs, chest and helmet. Stack them legs-chest-helmet under a frame
 * holder (the holder one block above the helmet) and hit the chest with a spanner to build the suit.
 */
public class CogworkBlock extends HorizontalDirectionalBlock {

	private final boolean chest;

	public CogworkBlock(Properties properties, boolean chest)
	{
		super(properties);
		this.chest = chest;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context)
	{
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (ToolHelper.getToolType(player.getItemInHand(hand)) != Tool.SPANNER)
			return InteractionResult.PASS;
		if (!level.isClientSide)
			tryBuild(level, pos, state, player);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	private void tryBuild(Level level, BlockPos pos, BlockState state, Player player)
	{
		if (!chest || !FrameBlock.isStation(level, pos.above(2)) || !level.getBlockState(pos.below()).is(MFRBlocks.BLOCK_COGWORK_LEGS.get())
				|| !level.getBlockState(pos.above()).is(MFRBlocks.BLOCK_COGWORK_HELM.get()))
			return;
		level.removeBlock(pos.below(), false);
		level.removeBlock(pos, false);
		level.removeBlock(pos.above(), false);
		CogworkEntity suit = new CogworkEntity(level);
		float angle = Direction.fromYRot(player.getYRot()).getOpposite().toYRot();
		suit.moveTo(pos.getX() + 0.5D, pos.getY() - 0.95D, pos.getZ() + 0.5D, angle, 0F);
		suit.setYHeadRot(angle);
		suit.setYBodyRot(angle);
		level.addFreshEntity(suit);
	}
}
