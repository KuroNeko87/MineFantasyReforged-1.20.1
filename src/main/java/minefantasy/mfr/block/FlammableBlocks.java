/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/**
 * Burnable variants of the vanilla block classes. FireBlock.setFlammable is private in 1.20.1, so flammability comes
 * from Forge's IForgeBlock hooks instead (1.12.2 got it from Material.WOOD / LEAVES). Values match vanilla:
 * wood spreads 5 / burns 20, leaves and thatch spread 30 / burn 60.
 */
public final class FlammableBlocks {

	public static final int WOOD_SPREAD = 5;
	public static final int WOOD_BURN = 20;
	public static final int LEAVES_SPREAD = 30;
	public static final int LEAVES_BURN = 60;

	private FlammableBlocks() {}

	public static class Simple extends Block {
		private final int spread;
		private final int burn;

		public Simple(Properties properties, int spread, int burn)
		{
			super(properties);
			this.spread = spread;
			this.burn = burn;
		}

		@Override
		public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
		{
			return burn;
		}

		@Override
		public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
		{
			return spread;
		}
	}

	public static class Slab extends SlabBlock {
		private final int spread;
		private final int burn;

		public Slab(Properties properties, int spread, int burn)
		{
			super(properties);
			this.spread = spread;
			this.burn = burn;
		}

		@Override
		public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
		{
			return burn;
		}

		@Override
		public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
		{
			return spread;
		}
	}

	public static class Stairs extends StairBlock {
		private final int spread;
		private final int burn;

		public Stairs(Supplier<BlockState> base, Properties properties, int spread, int burn)
		{
			super(base, properties);
			this.spread = spread;
			this.burn = burn;
		}

		@Override
		public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
		{
			return burn;
		}

		@Override
		public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
		{
			return spread;
		}
	}

	public static class Log extends RotatedPillarBlock {
		public Log(Properties properties)
		{
			super(properties);
		}

		@Override
		public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
		{
			return WOOD_BURN;
		}

		@Override
		public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
		{
			return WOOD_SPREAD;
		}
	}

	public static class Leaves extends LeavesBlock {
		public Leaves(Properties properties)
		{
			super(properties);
		}

		@Override
		public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
		{
			return LEAVES_BURN;
		}

		@Override
		public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction)
		{
			return LEAVES_SPREAD;
		}
	}
}
