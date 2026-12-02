/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.TroughBlockEntity;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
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

/**
 * Wooden trough (1.12.2 BlockTrough), tinted by its wood. Fill and empty it with buckets and water bottles; hot items
 * and tongs quench in it without damage. It keeps its water when broken.
 */
public class TroughBlock extends BaseEntityBlock {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	private static final VoxelShape SHAPE_NS = Block.box(0, 0, 2, 16, 7, 14);
	private static final VoxelShape SHAPE_EW = Block.box(2, 0, 0, 14, 7, 16);

	public TroughBlock(Properties properties)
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
		return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE_NS : SHAPE_EW;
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
		return new TroughBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return level.isClientSide ? null : createTickerHelper(type, MFRBlockEntities.TROUGH.get(), TroughBlockEntity::serverTick);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack)
	{
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof TroughBlockEntity trough)
			trough.setMaterial(MaterialHelper.getMain(stack));
	}

	/** Buckets and water bottles in and out (1.12.2 TileEntityTrough.interact) */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (!(level.getBlockEntity(pos) instanceof TroughBlockEntity trough))
			return InteractionResult.PASS;
		ItemStack stack = player.getItemInHand(hand);
		ItemStack result = null;
		int change = 0;
		if (!trough.isFull() && stack.is(Items.WATER_BUCKET))
		{
			result = new ItemStack(Items.BUCKET);
			change = TroughBlockEntity.BUCKET;
		}
		else if (!trough.isFull() && stack.is(Items.POTION) && PotionUtils.getPotion(stack) == Potions.WATER)
		{
			result = new ItemStack(Items.GLASS_BOTTLE);
			change = TroughBlockEntity.BOTTLE;
		}
		else if (trough.getFill() >= TroughBlockEntity.BOTTLE && stack.is(Items.GLASS_BOTTLE))
		{
			result = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
			change = -TroughBlockEntity.BOTTLE;
		}
		else if (trough.getFill() >= TroughBlockEntity.BUCKET && stack.is(Items.BUCKET))
		{
			result = new ItemStack(Items.WATER_BUCKET);
			change = -TroughBlockEntity.BUCKET;
		}
		if (result == null)
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (change > 0)
			trough.addWater(change);
		else
			trough.removeWater(-change);
		boolean filling = change > 0;
		if (!player.isCreative() || !filling)
		{
			stack.shrink(1);
			if (stack.isEmpty())
				player.setItemInHand(hand, result);
			else
				minefantasy.mfr.util.ItemUtil.giveOrDrop(player, result);
		}
		level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.125F + level.random.nextFloat() / 4F,
				0.5F + level.random.nextFloat());
		return InteractionResult.CONSUME;
	}
}
