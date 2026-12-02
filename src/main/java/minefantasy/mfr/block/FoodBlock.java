/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Cakes, pies and cheese wheels (1.12.2 BlockCakeMFR, BlockPie, BlockCheeseWheel). Cut slices off with a knife (a
 * progressive transformation recipe); each cut raises "bites" and the last one takes the block. Placed on solid
 * ground only, never stacked on another one; breaking one loses it.
 */
public class FoodBlock extends Block {

	public static final IntegerProperty BITES = IntegerProperty.create("bites", 0, 8);

	public enum Shape {
		CAKE(1, 15, 8, new double[] {15, 13.5, 12, 10.5, 9, 7.5, 6, 4.5, 3}),
		PIE(1, 15, 6, new double[] {15, 13.5, 12, 10.5, 9, 7.5, 6, 4.5, 3}),
		CHEESE(4, 12, 5, new double[] {12, 11.5, 10.5, 9.5, 8.5, 7.5, 6.5, 5.5, 5});

		private final VoxelShape[] shapes = new VoxelShape[9];

		/** 1.12.2 AABBs: the far edge recedes with every slice cut */
		Shape(double min, double max, double height, double[] ends)
		{
			for (int i = 0; i < shapes.length; i++)
				shapes[i] = Block.box(min, 0, min, max, height, ends[i]);
		}
	}

	private final Shape shape;

	public FoodBlock(Properties properties, Shape shape)
	{
		super(properties);
		this.shape = shape;
		registerDefaultState(stateDefinition.any().setValue(BITES, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(BITES);
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return shape.shapes[state.getValue(BITES)];
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos)
	{
		BlockState below = level.getBlockState(pos.below());
		return !(below.getBlock() instanceof FoodBlock) && below.isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context)
	{
		BlockState state = defaultBlockState();
		return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
	}

	/** Pops off as an item when what it stands on goes */
	@Override
	@SuppressWarnings("deprecation")
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving)
	{
		if (!level.isClientSide && !state.canSurvive(level, pos))
		{
			if (state.getValue(BITES) == 0)
				popResource(level, pos, new ItemStack(this));
			level.removeBlock(pos, false);
		}
	}
}
