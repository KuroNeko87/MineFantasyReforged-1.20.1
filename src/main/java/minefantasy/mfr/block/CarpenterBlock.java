/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.CarpenterBlockEntity;
import minefantasy.mfr.tool.IToolMFR;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/**
 * Carpenter bench (1.12.2 BlockCarpenter). Right-click the top to craft with the held tool or bare hand, anything
 * else opens it; it needs free space above, like 1.12.2.
 */
public class CarpenterBlock extends BaseEntityBlock {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

	public CarpenterBlock(Properties properties)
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

	@Override
	@SuppressWarnings("deprecation")
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.MODEL;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new CarpenterBlockEntity(pos, state);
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
		if (hand != InteractionHand.MAIN_HAND || !hasRoom(level, pos))
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (level.getBlockEntity(pos) instanceof CarpenterBlockEntity bench && player instanceof ServerPlayer serverPlayer)
		{
			if (hit.getDirection() != Direction.UP || !bench.tryCraft(serverPlayer))
				if (!onSideClick(serverPlayer, bench))
					NetworkHooks.openScreen(serverPlayer, bench, pos);
		}
		return InteractionResult.CONSUME;
	}

	/** A click that didn't craft; true if it did something else instead of opening the bench (washing a kitchen bench) */
	protected boolean onSideClick(ServerPlayer player, CarpenterBlockEntity bench)
	{
		return false;
	}

	/** Holding a crafting tool, the left click crafts instead of breaking the bench */
	public static boolean isWorkingTool(ItemStack held)
	{
		return held.getItem() instanceof IToolMFR;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CarpenterBlockEntity bench)
			for (int slot = 0; slot < bench.getInventory().getSlots(); slot++)
				Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), bench.getInventory().getStackInSlot(slot));
		super.onRemove(state, level, pos, newState, moved);
	}
}
