/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.storage;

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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Wooden tool rack (1.12.2 BlockRack), hung on a wall and tinted by its wood. Right-click one of its four hooks with a
 * tool or weapon to hang it, with an empty hand to take it back.
 */
public class RackBlock extends BaseEntityBlock {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	private static final VoxelShape NORTH = Block.box(0, 0, 12, 16, 16, 16);
	private static final VoxelShape SOUTH = Block.box(0, 0, 0, 16, 16, 4);
	private static final VoxelShape WEST = Block.box(12, 0, 0, 16, 16, 16);
	private static final VoxelShape EAST = Block.box(0, 0, 0, 4, 16, 16);

	public RackBlock(Properties properties)
	{
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FACING);
	}

	/** Against the wall that was clicked, or facing the player when placed on a floor */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context)
	{
		Direction face = context.getClickedFace();
		Direction facing = face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getOpposite();
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation)
	{
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return switch (state.getValue(FACING))
		{
			case SOUTH -> SOUTH;
			case WEST -> WEST;
			case EAST -> EAST;
			default -> NORTH;
		};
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
		return new RackBlockEntity(pos, state);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack)
	{
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof RackBlockEntity rack)
			rack.setMaterial(MaterialHelper.getMain(stack));
	}

	/** The hook under the cursor, counted along the rack's face as 1.12.2 drew them */
	public static int getSlot(Direction facing, BlockPos pos, Vec3 hit)
	{
		double x = hit.x - pos.getX();
		double z = hit.z - pos.getZ();
		double along = switch (facing)
		{
			case SOUTH -> x;
			case WEST -> z;
			case EAST -> 1D - z;
			default -> 1D - x;
		};
		return Math.max(0, Math.min(RackBlockEntity.SLOTS - 1, (int) Math.floor(along * RackBlockEntity.SLOTS)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof RackBlockEntity rack))
			return InteractionResult.PASS;
		int slot = getSlot(state.getValue(FACING), pos, hit.getLocation());
		ItemStack held = player.getMainHandItem();
		ItemStack hung = rack.getItem(slot);
		if (held.isEmpty() && !hung.isEmpty())
		{
			if (!level.isClientSide)
			{
				player.setItemInHand(hand, hung);
				rack.setItem(slot, ItemStack.EMPTY);
				level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.6F, 1F);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (hung.isEmpty() && rack.canHang(held))
		{
			if (!level.isClientSide)
			{
				rack.setItem(slot, held.copy());
				if (!player.getAbilities().instabuild)
					player.setItemInHand(hand, ItemStack.EMPTY);
				level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1F);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.PASS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof RackBlockEntity rack)
			rack.dropContents();
		super.onRemove(state, level, pos, newState, moved);
	}
}
