/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.BellowsBlockEntity;
import minefantasy.mfr.init.MFRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Bellows (1.12.2 BlockBellows). Placed pointing away from you, at a forge; right-click to pump, or jump on them.
 * Drawn by a block entity renderer (the squeeze animation).
 */
public class BellowsBlock extends BaseEntityBlock {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	private static final Map<Direction, VoxelShape> SHAPES = Map.of(
			Direction.WEST, Block.box(0, 0, 3, 11.2, 15.2, 13),
			Direction.EAST, Block.box(4.8, 0, 3, 16, 15.2, 13),
			Direction.SOUTH, Block.box(3, 0, 4.8, 13, 15.2, 16),
			Direction.NORTH, Block.box(3, 0, 0, 13, 15.2, 11.2));

	public BellowsBlock(Properties properties)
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
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	@SuppressWarnings("deprecation")
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new BellowsBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return createTickerHelper(type, MFRBlockEntities.BELLOWS.get(), BellowsBlockEntity::tick);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof BellowsBlockEntity bellows)
			bellows.pump(2F);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** Landing on the bellows pumps them (1.12.2 onFallenUpon) */
	@Override
	public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance)
	{
		super.fallOn(level, state, pos, entity, fallDistance);
		if (!level.isClientSide && entity instanceof LivingEntity && fallDistance > 1 && entity.getDeltaMovement().y < -0.4
				&& level.getBlockEntity(pos) instanceof BellowsBlockEntity bellows)
			bellows.pump(2F);
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param)
	{
		if (id == BellowsBlockEntity.PRESS_EVENT && level.getBlockEntity(pos) instanceof BellowsBlockEntity bellows)
		{
			bellows.setPress(param);
			return true;
		}
		return super.triggerEvent(state, level, pos, id, param);
	}
}
