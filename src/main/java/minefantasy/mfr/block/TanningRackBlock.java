/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.TanningRackBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Tanning rack (1.12.2 BlockTanningRack): tier 0 shabby, 1 refined, 2 the advanced metal rack (1.12.2
 * BlockEngineerTanner), worked by its lever: sneak-right-click or a redstone signal.
 */
public class TanningRackBlock extends BaseEntityBlock {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	private static final VoxelShape NORTH_SOUTH = Block.box(0, 0, 5.5, 16, 19, 10.5);
	private static final VoxelShape EAST_WEST = Block.box(5.5, 0, 0, 10.5, 19, 16);

	private final int tier;

	public TanningRackBlock(Properties properties, int tier)
	{
		super(properties);
		this.tier = tier;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	public int getTier()
	{
		return tier;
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
	public BlockState rotate(BlockState state, Rotation rotation)
	{
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror)
	{
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
	}

	@Override
	@SuppressWarnings("deprecation")
	public RenderShape getRenderShape(BlockState state)
	{
		return tier >= 2 ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
	}

	@Nullable
	@Override
	public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level level, BlockState state,
			net.minecraft.world.level.block.entity.BlockEntityType<T> type)
	{
		return tier >= 2 ? createTickerHelper(type, minefantasy.mfr.init.MFRBlockEntities.TANNING_RACK.get(), TanningRackBlockEntity::tick) : null;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving)
	{
		super.neighborChanged(state, level, pos, block, from, moving);
		if (tier >= 2 && !level.isClientSide && level.hasNeighborSignal(pos) && level.getBlockEntity(pos) instanceof TanningRackBlockEntity rack)
			rack.pullLever(null);
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param)
	{
		if (id == TanningRackBlockEntity.LEVER_EVENT && level.getBlockEntity(pos) instanceof TanningRackBlockEntity rack)
		{
			rack.setLeverPulled();
			return true;
		}
		return super.triggerEvent(state, level, pos, id, param);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new TanningRackBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof TanningRackBlockEntity rack))
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		rack.setKnownResearch(TanningRackBlockEntity.researchOf(player));
		if (tier >= 2 && player.isShiftKeyDown())
			return rack.pullLever(player) ? InteractionResult.CONSUME : InteractionResult.PASS;
		return rack.interact(player, false) ? InteractionResult.CONSUME : InteractionResult.PASS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean hasAnalogOutputSignal(BlockState state)
	{
		return true;
	}

	@Override
	@SuppressWarnings("deprecation")
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos)
	{
		return level.getBlockEntity(pos) instanceof TanningRackBlockEntity rack
				? net.minecraftforge.items.ItemHandlerHelper.calcRedstoneFromInventory(rack.getInventory()) : 0;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TanningRackBlockEntity rack)
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), rack.getHung());
		super.onRemove(state, level, pos, newState, moved);
	}
}
