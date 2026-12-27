/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.CrossbowBenchBlockEntity;
import minefantasy.mfr.recipe.GridRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/**
 * Crossbow bench (1.12.2 BlockCrossbowBench): put a stock and arms (and a mod or muzzle) in, then hit the top with
 * a spanner (either click) until the crossbow is put together. Needs the "crossbows" research and free space above.
 */
public class CrossbowBenchBlock extends HorizontalDirectionalBlock implements EntityBlock {

	public static final String RESEARCH = "crossbows";
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

	public CrossbowBenchBlock(Properties properties)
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
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return SHAPE;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new CrossbowBenchBlockEntity(pos, state);
	}

	public static boolean hasRoom(Level level, BlockPos pos)
	{
		BlockPos above = pos.above();
		return level.isEmptyBlock(above) || !level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof CrossbowBenchBlockEntity bench))
			return InteractionResult.PASS;
		if (!GridRecipe.knowsResearch(player, RESEARCH))
		{
			if (!level.isClientSide)
				player.sendSystemMessage(Component.translatable("knowledge.unknownUse"));
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (!hasRoom(level, pos))
			return InteractionResult.PASS;
		if (!level.isClientSide)
		{
			boolean worked = hit.getDirection() == Direction.UP && bench.tryCraft((ServerPlayer) player);
			if (!worked)
				NetworkHooks.openScreen((ServerPlayer) player, bench, pos);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CrossbowBenchBlockEntity bench)
		{
			ItemStackHandler inventory = bench.getInventory();
			for (int slot = 0; slot < inventory.getSlots(); slot++)
				Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), inventory.getStackInSlot(slot));
		}
		super.onRemove(state, level, pos, newState, moved);
	}
}
