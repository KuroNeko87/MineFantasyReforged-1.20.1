/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Smoke pipe (1.12.2 BlockChimneyPipe): a thin pipe that joins any chimney or pipe around it, in all six directions */
public class ChimneyPipeBlock extends ChimneyBlock {

	private static final VoxelShape CORE = Block.box(2, 2, 2, 14, 14, 14);

	public ChimneyPipeBlock(Properties properties, int size)
	{
		super(properties, size, false, false);
		BlockState state = stateDefinition.any();
		for (BooleanProperty property : PipeBlock.PROPERTY_BY_DIRECTION.values())
			state = state.setValue(property, false);
		registerDefaultState(state);
	}

	@Override
	public boolean isPipe()
	{
		return true;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST, PipeBlock.UP, PipeBlock.DOWN);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context)
	{
		BlockState state = defaultBlockState();
		for (Direction direction : Direction.values())
			state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction),
					context.getLevel().getBlockState(context.getClickedPos().relative(direction)).getBlock() instanceof ChimneyBlock);
		return state;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos)
	{
		return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction), neighbour.getBlock() instanceof ChimneyBlock);
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		VoxelShape shape = CORE;
		for (Direction direction : Direction.values())
			if (state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction)))
				shape = Shapes.or(shape, arm(direction));
		return shape;
	}

	private static VoxelShape arm(Direction direction)
	{
		return switch (direction)
		{
			case NORTH -> Block.box(2, 2, 0, 14, 14, 2);
			case SOUTH -> Block.box(2, 2, 14, 14, 14, 16);
			case WEST -> Block.box(0, 2, 2, 2, 14, 14);
			case EAST -> Block.box(14, 2, 2, 16, 14, 14);
			case UP -> Block.box(2, 14, 2, 14, 16, 14);
			case DOWN -> Block.box(2, 0, 2, 14, 2, 14);
		};
	}
}
