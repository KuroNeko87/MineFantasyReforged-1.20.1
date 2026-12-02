/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.ResearchBenchBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/**
 * Research bench (1.12.2 BlockResearchBench). Put an artefact in it, then click the top (right or left click) to study;
 * talismans finish the study at once. Clicking a side, or the top with nothing to study, opens the bench. Needs free
 * space above it, like 1.12.2.
 */
public class ResearchBenchBlock extends HorizontalDirectionalBlock implements EntityBlock {

	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

	public ResearchBenchBlock(Properties properties)
	{
		super(properties);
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
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return SHAPE;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new ResearchBenchBlockEntity(pos, state);
	}

	private static boolean hasRoom(Level level, BlockPos pos)
	{
		BlockPos above = pos.above();
		return level.isEmptyBlock(above) || !level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (!hasRoom(level, pos))
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (level.getBlockEntity(pos) instanceof ResearchBenchBlockEntity bench && player instanceof ServerPlayer serverPlayer)
		{
			if (!(hit.getDirection() == Direction.UP && bench.study(serverPlayer)))
				NetworkHooks.openScreen(serverPlayer, bench, pos);
		}
		return InteractionResult.CONSUME;
	}

	/** Left click studies too (1.12.2 onBlockClicked) */
	@Override
	@SuppressWarnings("deprecation")
	public void attack(BlockState state, Level level, BlockPos pos, Player player)
	{
		if (!level.isClientSide && hasRoom(level, pos) && level.getBlockEntity(pos) instanceof ResearchBenchBlockEntity bench
				&& player instanceof ServerPlayer serverPlayer)
			bench.study(serverPlayer);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ResearchBenchBlockEntity bench)
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), bench.getInventory().getStackInSlot(0));
		super.onRemove(state, level, pos, newState, moved);
	}
}
