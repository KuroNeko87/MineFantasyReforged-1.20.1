/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.AnvilBlockEntity;
import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.heating.TongsItem;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/**
 * Anvil (1.12.2 BlockAnvilMF), stone to red/blue steel; the tier decides which recipes it is good for. Glows faintly
 * while hot metal is on it.
 * <p>
 * Right-click the top with a hammer to work (left-click works the other way, see {@link minefantasy.mfr.blockentity.AnvilBlockEntity}),
 * with tongs to take the result or lay the held item on the grid; anything else opens the anvil.
 */
public class AnvilBlock extends BaseEntityBlock {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	private static final VoxelShape STONE_NS = Block.box(3, 0, 5, 13, 13, 11);
	private static final VoxelShape STONE_EW = Block.box(5, 0, 3, 11, 13, 13);
	private static final VoxelShape METAL_NS = Block.box(0, 0, 5, 16, 13, 11);
	private static final VoxelShape METAL_EW = Block.box(5, 0, 0, 11, 13, 16);

	private final int tier;
	private final boolean stone;

	public AnvilBlock(Properties properties, int tier, boolean stone)
	{
		super(properties);
		this.tier = tier;
		this.stone = stone;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
	}

	public int getTier()
	{
		return tier;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FACING, LIT);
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
		boolean northSouth = state.getValue(FACING).getAxis() == Direction.Axis.Z;
		return stone ? (northSouth ? STONE_NS : STONE_EW) : (northSouth ? METAL_NS : METAL_EW);
	}

	@Override
	@SuppressWarnings("deprecation")
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.MODEL;
	}

	@Override
	public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos)
	{
		return state.getValue(LIT) ? 5 : 0;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new AnvilBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return level.isClientSide ? null : createTickerHelper(type, MFRBlockEntities.ANVIL.get(), AnvilBlockEntity::serverTick);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof AnvilBlockEntity anvil))
			return InteractionResult.PASS;
		ItemStack held = player.getMainHandItem();
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		ServerPlayer serverPlayer = (ServerPlayer) player;
		boolean top = hit.getDirection() == Direction.UP;
		if (top && held.getItem() instanceof TongsItem && useTongs(player, held, anvil))
			return InteractionResult.CONSUME;
		if (!top || !anvil.tryCraft(serverPlayer, true))
			NetworkHooks.openScreen(serverPlayer, anvil, pos);
		else
			sparks(level, hit.getLocation());
		return InteractionResult.CONSUME;
	}

	/** Left-click work and sneak-left-click upset, called from the left click event so hammering doesn't mine the anvil */
	public static void leftClick(ServerPlayer player, AnvilBlockEntity anvil, Vec3 where)
	{
		if (player.isShiftKeyDown())
			anvil.upset(player);
		else if (anvil.tryCraft(player, false))
			sparks(player.level(), where);
	}

	/** Holding a hammer, the left click works the anvil instead of breaking it */
	public static boolean isWorkingTool(ItemStack held)
	{
		Tool tool = ToolHelper.getToolType(held);
		return tool == Tool.HAMMER || tool == Tool.HEAVY_HAMMER;
	}

	private static void sparks(Level level, Vec3 where)
	{
		if (level instanceof ServerLevel server)
		{
			server.sendParticles(ParticleTypes.CRIT, where.x, where.y + 0.1, where.z, 6, 0.1, 0.05, 0.1, 0.15);
			server.sendParticles(ParticleTypes.SMALL_FLAME, where.x, where.y + 0.1, where.z, 2, 0.05, 0.02, 0.05, 0.01);
		}
	}

	/** Empty tongs take a hot result; full tongs lay their item in the first free grid slot (1.12.2 onUsedTongs) */
	private static boolean useTongs(Player player, ItemStack tongs, AnvilBlockEntity anvil)
	{
		ItemStack result = anvil.getInventory().getStackInSlot(AnvilBlockEntity.OUTPUT);
		ItemStack grabbed = TongsItem.getHeld(tongs);
		if (grabbed.isEmpty())
		{
			if (Heatable.isHot(result) && TongsItem.trySetHeld(tongs, result))
			{
				anvil.getInventory().setStackInSlot(AnvilBlockEntity.OUTPUT, ItemStack.EMPTY);
				return true;
			}
			return false;
		}
		for (int slot = 0; slot < AnvilBlockEntity.OUTPUT; slot++)
			if (anvil.getInventory().getStackInSlot(slot).isEmpty())
			{
				anvil.getInventory().setStackInSlot(slot, grabbed);
				TongsItem.clearHeld(tongs, player);
				return true;
			}
		return false;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack)
	{
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof AnvilBlockEntity anvil)
			anvil.reassignHitValues();
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof AnvilBlockEntity anvil)
			for (int slot = 0; slot < anvil.getInventory().getSlots(); slot++)
				Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), anvil.getInventory().getStackInSlot(slot));
		super.onRemove(state, level, pos, newState, moved);
	}
}
