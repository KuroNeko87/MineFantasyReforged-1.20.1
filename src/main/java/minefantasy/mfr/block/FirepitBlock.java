/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.FirepitBlockEntity;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Firepit (1.12.2 BlockFirepit). Right-click with sticks or timber to add fuel, with flint and steel to light it;
 * while it burns, right-click with raw food to roast it by hand (it may burn), or put a stove or oven on it (a stand
 * appears). Items dropped in sit in the middle; walking into a lit one burns. It leaves nothing when broken.
 */
public class FirepitBlock extends BaseEntityBlock {

	public static final BooleanProperty BURNING = BooleanProperty.create("burning");
	public static final BooleanProperty PLANKS = BooleanProperty.create("planks");
	public static final BooleanProperty UNDER = BooleanProperty.create("under");
	private static final VoxelShape SHAPE = Block.box(3.2, 0, 3.2, 12.8, 8, 12.8);

	public FirepitBlock(Properties properties)
	{
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(BURNING, false).setValue(PLANKS, false).setValue(UNDER, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(BURNING, PLANKS, UNDER);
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

	/** The stand shows when a stove or oven sits on it */
	@Override
	@SuppressWarnings("deprecation")
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos)
	{
		if (direction == Direction.UP)
			return state.setValue(UNDER, neighbour.getBlock() instanceof RoastBlock);
		return state;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new FirepitBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return level.isClientSide ? null : createTickerHelper(type, MFRBlockEntities.FIREPIT.get(), FirepitBlockEntity::serverTick);
	}

	@Override
	public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context)
	{
		return defaultBlockState().setValue(UNDER, context.getLevel().getBlockState(context.getClickedPos().above()).getBlock() instanceof RoastBlock);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		ItemStack held = player.getItemInHand(hand);
		if (held.isEmpty() || !(level.getBlockEntity(pos) instanceof FirepitBlockEntity firepit))
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (firepit.addFuel(held))
		{
			if (!player.getAbilities().instabuild)
			{
				ItemStack remainder = held.getCraftingRemainingItem();
				held.shrink(1);
				minefantasy.mfr.util.ItemUtil.giveOrDrop(player, remainder);
			}
			return InteractionResult.CONSUME;
		}
		if (firepit.isBurning())
		{
			if (held.isEdible())
				roast(level, pos, player, held);
			return InteractionResult.CONSUME;
		}
		if (held.getItem() instanceof FlintAndSteelItem || held.getItem() instanceof FireChargeItem
				|| held.getItem() instanceof minefantasy.mfr.gadget.TinderboxItem)
		{
			if (firepit.getFuel() > 0 && minefantasy.mfr.gadget.TinderboxItem.tryLight(level, pos, player, hand)
					== minefantasy.mfr.gadget.TinderboxItem.Result.LIT)
				firepit.ignite();
			return InteractionResult.CONSUME;
		}
		return InteractionResult.PASS;
	}

	/**
	 * Roasting on a stick: each click has a 1 in 10 chance; then 75% (plus a quarter of the provisioning level) that it
	 * comes out cooked rather than burnt (1.12.2 TileEntityFirepit.tryCook)
	 */
	private static void roast(Level level, BlockPos pos, Player player, ItemStack held)
	{
		var smelting = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(held), level);
		if (smelting.isEmpty())
			return;
		ItemStack result = smelting.get().getResultItem(level.registryAccess());
		if (result.isEmpty() || level.random.nextInt(10) != 0)
			return;
		float chance = 75F + Skills.getLevel(player, Skill.PROVISIONING) / 4F;
		boolean success = level.random.nextFloat() * 100F < chance;
		ItemEntity drop = new ItemEntity(level, player.getX(), player.getY(), player.getZ(),
				success ? result.copy() : new ItemStack(MFRItems.BURNT_FOOD.get()));
		drop.setPickUpDelay(10);
		drop.setDeltaMovement(0, 0, 0);
		level.addFreshEntity(drop);
		Skills.addXP(player, Skill.PROVISIONING, success ? 2 : 1);
		if (!player.getAbilities().instabuild)
		{
			ItemStack remainder = held.getCraftingRemainingItem();
			held.shrink(1);
			minefantasy.mfr.util.ItemUtil.giveOrDrop(player, remainder);
		}
	}

	/** Items sit in the middle; a lit pit burns what walks in (1.12.2 onEntityCollision) */
	@Override
	@SuppressWarnings("deprecation")
	public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity)
	{
		if (level.isClientSide || state.getValue(UNDER))
			return;
		if (entity instanceof ItemEntity)
		{
			entity.setDeltaMovement(0, 0, 0);
			entity.setPos(pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5);
		}
		else if (state.getValue(BURNING) && entity instanceof LivingEntity)
		{
			entity.hurt(level.damageSources().inFire(), 1F);
			entity.setSecondsOnFire(2);
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random)
	{
		if (!state.getValue(BURNING))
			return;
		if (random.nextInt(10) == 0)
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
					random.nextFloat(), random.nextFloat() * 0.7F + 0.3F, false);
		for (int i = 0; i < 3; i++)
		{
			double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
			double y = pos.getY() + random.nextDouble() * 0.5;
			double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
			level.addParticle(ParticleTypes.FLAME, x, y, z, 0, 0, 0);
			level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0, 0);
		}
	}
}
