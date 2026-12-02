/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.init.MFRItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeHooks;

/**
 * Berry bushes (1.12.2 BlockBerryBush): grow through five stages; right-click a ripe one for berries (1 in 10 juicy
 * berries) and it starts over. Bone meal speeds them up; shears take the whole bush.
 */
public class BerryBushBlock extends BushBlock implements BonemealableBlock {

	public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 4);
	public static final int MAX_AGE = 4;
	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

	public BerryBushBlock(Properties properties)
	{
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(AGE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(AGE);
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return SHAPE;
	}

	@Override
	public boolean isRandomlyTicking(BlockState state)
	{
		return state.getValue(AGE) < MAX_AGE;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
	{
		int age = state.getValue(AGE);
		if (age < MAX_AGE && ForgeHooks.onCropsGrowPre(level, pos, state, random.nextInt(8) == 0))
		{
			BlockState grown = state.setValue(AGE, age + 1);
			level.setBlock(pos, grown, Block.UPDATE_CLIENTS);
			ForgeHooks.onCropsGrowPost(level, pos, state);
		}
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (state.getValue(AGE) < MAX_AGE)
			return InteractionResult.PASS;
		if (!level.isClientSide)
		{
			RandomSource random = level.random;
			popResource(level, pos, new ItemStack(random.nextInt(10) == 0 ? MFRItems.BERRIES_JUICY.get() : MFRItems.BERRIES.get()));
			level.setBlock(pos, state.setValue(AGE, 0), Block.UPDATE_CLIENTS);
			level.playSound(null, pos, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 0.3F, random.nextFloat() * 0.8F + 0.1F);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean isClient)
	{
		return state.getValue(AGE) < MAX_AGE;
	}

	@Override
	public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state)
	{
		return true;
	}

	@Override
	public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state)
	{
		level.setBlock(pos, state.setValue(AGE, Math.min(MAX_AGE, state.getValue(AGE) + 2 + random.nextInt(2))), Block.UPDATE_CLIENTS);
	}
}
