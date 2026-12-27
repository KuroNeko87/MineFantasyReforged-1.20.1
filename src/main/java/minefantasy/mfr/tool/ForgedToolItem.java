/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.tool;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.stamina.Stamina;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A forged (material) or stone digging tool, see {@link DigTool}. Forged tools take their durability, dig speed,
 * damage and harvest level from their head and haft materials.
 */
public class ForgedToolItem extends DiggerItem implements IMaterialItem {

	/** 1.12.2 ConfigTools "Heavy ruin-drop chance": the share of the extra blocks a heavy tool breaks that drop nothing */
	// HEAVY_RUIN_CHANCE, LUMBER_MAX_LOGS, HANDPICK_DOUBLE_DROP: config [tools] since M9c

	private final DigTool kind;
	private final boolean custom;
	private final float designSpeed;
	private final MFRRarity rarity;

	/**
	 * @param custom      forged (material NBT) or a fixed stone tool
	 * @param designSpeed design modifier on dig speed (ornate and dragonforged picks dig 25% faster)
	 */
	public ForgedToolItem(Properties properties, DigTool kind, boolean custom, float designSpeed, MFRRarity rarity)
	{
		super(kind.getBaseDamage(), kind.getAttackSpeed(), custom ? MFRTiers.CUSTOM : MFRTiers.STONE, kind.getMineable(),
				properties.durability((custom ? MFRTiers.CUSTOM : MFRTiers.STONE).getUses() * kind.getDurabilityMultiplier()));
		this.kind = kind;
		this.custom = custom;
		this.designSpeed = designSpeed;
		this.rarity = rarity;
	}

	public DigTool getKind()
	{
		return kind;
	}

	// ------------------------------------------------------------------ material stats

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		int forged = MaterialTools.getMaxDamage(stack, super.getMaxDamage(stack));
		return MaterialTools.isCustom(stack) ? forged * kind.getDurabilityMultiplier() : forged;
	}

	public float getDigSpeed(ItemStack stack)
	{
		return MaterialTools.getDigSpeed(stack, getTier().getSpeed(), kind.getSpeedModifier() * designSpeed);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state)
	{
		if (kind == DigTool.SCYTHE)
			return state.is(BlockTags.LEAVES) || state.is(BlockTags.SWORD_EFFICIENT) ? Math.max(1.5F, getDigSpeed(stack)) : 1F;
		return kind.mines(state) ? getDigSpeed(stack) : 1F;
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state)
	{
		if (!kind.mines(state))
			return false;
		return MaterialTools.getHarvestLevel(stack, getTier().getLevel()) >= MaterialTools.getRequiredLevel(state);
	}

	public float getAttackDamage(ItemStack stack)
	{
		return kind.getBaseDamage() + MaterialTools.getSharpness(stack, getTier().getAttackDamageBonus());
	}

	@Override
	@SuppressWarnings("deprecation")
	public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack)
	{
		if (slot != EquipmentSlot.MAINHAND)
			return super.getAttributeModifiers(slot, stack);
		return ImmutableMultimap.of(
				Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Tool modifier", getAttackDamage(stack), AttributeModifier.Operation.ADDITION),
				Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Tool modifier", kind.getAttackSpeed(), AttributeModifier.Operation.ADDITION));
	}

	@Override
	public int getEnchantmentValue(ItemStack stack)
	{
		return MaterialTools.getEnchantability(stack, getTier().getEnchantmentValue());
	}

	@Override
	public boolean isValidRepairItem(ItemStack stack, ItemStack repair)
	{
		return false;
	}

	@Override
	public Rarity getRarity(ItemStack stack)
	{
		return MaterialHelper.getRarity(stack, rarity);
	}

	@Override
	public boolean canPerformAction(ItemStack stack, ToolAction action)
	{
		return switch (kind)
		{
			case PICK, HEAVY_PICK, HANDPICK -> ToolActions.DEFAULT_PICKAXE_ACTIONS.contains(action);
			case AXE, LUMBER -> ToolActions.DEFAULT_AXE_ACTIONS.contains(action);
			case SPADE, HEAVY_SHOVEL, TROW -> ToolActions.DEFAULT_SHOVEL_ACTIONS.contains(action);
			case HOE -> ToolActions.DEFAULT_HOE_ACTIONS.contains(action);
			case MATTOCK -> ToolActions.DEFAULT_PICKAXE_ACTIONS.contains(action) || action == ToolActions.SHOVEL_DIG;
			case SCYTHE -> action == ToolActions.HOE_DIG || action == ToolActions.SWORD_DIG;
		};
	}

	// ------------------------------------------------------------------ using

	/** Strip/scrape logs, flatten paths, till soil like the vanilla tools; mattocks make roads; scythes reap */
	@Override
	public InteractionResult useOn(UseOnContext context)
	{
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		BlockState state = level.getBlockState(pos);
		if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack))
			return InteractionResult.PASS;
		switch (kind)
		{
			case AXE, LUMBER ->
			{
				if (modify(context, ToolActions.AXE_STRIP, SoundEvents.AXE_STRIP, -1)
						|| modify(context, ToolActions.AXE_SCRAPE, SoundEvents.AXE_SCRAPE, 3005)
						|| modify(context, ToolActions.AXE_WAX_OFF, SoundEvents.AXE_WAX_OFF, 3004))
					return InteractionResult.sidedSuccess(level.isClientSide);
			}
			case SPADE, HEAVY_SHOVEL, TROW ->
			{
				if (context.getClickedFace() != Direction.DOWN && level.getBlockState(pos.above()).isAir()
						&& modify(context, ToolActions.SHOVEL_FLATTEN, SoundEvents.SHOVEL_FLATTEN, -1))
					return InteractionResult.sidedSuccess(level.isClientSide);
			}
			case HOE ->
			{
				if (modify(context, ToolActions.HOE_TILL, SoundEvents.HOE_TILL, -1))
					return InteractionResult.sidedSuccess(level.isClientSide);
			}
			case MATTOCK ->
			{
				return makeRoad(level, pos, state, player, stack);
			}
			case SCYTHE ->
			{
				if (player != null && reap(level, pos, state, player, stack))
				{
					player.swing(context.getHand());
					return InteractionResult.sidedSuccess(level.isClientSide);
				}
			}
			default ->
			{
			}
		}
		return InteractionResult.PASS;
	}

	private boolean modify(UseOnContext context, ToolAction action, SoundEvent sound, int levelEvent)
	{
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState modified = level.getBlockState(pos).getToolModifiedState(context, action, false);
		if (modified == null)
			return false;
		level.playSound(context.getPlayer(), pos, sound, SoundSource.BLOCKS, 1F, 1F);
		if (levelEvent >= 0)
			level.levelEvent(context.getPlayer(), levelEvent, pos, 0);
		if (!level.isClientSide)
		{
			level.setBlock(pos, modified, Block.UPDATE_ALL_IMMEDIATE);
			if (context.getPlayer() != null)
				context.getItemInHand().hurtAndBreak(1, context.getPlayer(), entity -> entity.broadcastBreakEvent(context.getHand()));
		}
		return true;
	}

	/** Grass, dirt and paths become mud roads, cobblestone and limestone cobble their roads (1.12.2 ItemMattock) */
	private InteractionResult makeRoad(Level level, BlockPos pos, BlockState state, @Nullable Player player, ItemStack stack)
	{
		if (!level.getBlockState(pos.above()).isAir())
			return InteractionResult.PASS;
		Block road = null;
		if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.DIRT_PATH) || state.is(Blocks.COARSE_DIRT))
			road = MFRBlocks.MUD_ROAD.get();
		else if (state.is(Blocks.COBBLESTONE))
			road = MFRBlocks.COBBLESTONE_ROAD.get();
		else if (state.is(MFRBlocks.LIMESTONE_COBBLE.get()))
			road = MFRBlocks.LIMESTONE_ROAD.get();
		if (road == null)
			return InteractionResult.PASS;
		BlockState roadState = road.defaultBlockState();
		level.playSound(player, pos, roadState.getSoundType().getHitSound(), SoundSource.BLOCKS, (roadState.getSoundType().getVolume() + 1F) / 2F,
				roadState.getSoundType().getPitch() * 0.8F);
		if (!level.isClientSide)
		{
			level.setBlock(pos, roadState, Block.UPDATE_CLIENTS);
			if (player != null)
				stack.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	private static boolean isPlant(BlockState state, Level level, BlockPos pos)
	{
		return state.getDestroySpeed(level, pos) == 0F && (state.getBlock() instanceof BushBlock || state.is(BlockTags.REPLACEABLE)
				|| state.is(BlockTags.CROPS) || state.is(BlockTags.FLOWERS));
	}

	private static boolean isLeaf(BlockState state)
	{
		return state.is(BlockTags.LEAVES) || state.is(Blocks.VINE);
	}

	/** Plants within 5 blocks, or leaves within 3, are cut and drop (1.12.2 ItemScythe.cutGrass) */
	private boolean reap(Level level, BlockPos pos, BlockState state, Player player, ItemStack stack)
	{
		boolean leaves = isLeaf(state);
		if (!leaves && !isPlant(state, level, pos))
			return false;
		if (level.isClientSide)
			return true;
		if (!Stamina.hasFraction(player, 0.1F))
			return false;
		int radius = leaves ? 3 : 5;
		for (BlockPos target : BlockPos.betweenClosed(pos.offset(-radius, -radius, -radius), pos.offset(radius, radius, radius)))
		{
			if (target.distSqr(pos) >= radius * radius || stack.isEmpty() || !Stamina.isAny(player))
				continue;
			BlockState found = level.getBlockState(target);
			if (leaves ? !isLeaf(found) : !isPlant(found, level, target))
				continue;
			if (!player.isCreative())
				Block.dropResources(found, level, target, level.getBlockEntity(target), player, stack);
			level.removeBlock(target, false);
			level.playSound(null, target, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 1F, 1F);
			BlockState below = level.getBlockState(target.below());
			if (below.is(Blocks.FARMLAND) && level.random.nextInt(4) == 0)
				level.setBlockAndUpdate(target.below(), Blocks.DIRT.defaultBlockState());
			stack.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
			Stamina.tire(player, 1F);
		}
		return true;
	}

	/** Picks: right-click a block to see whether it can be mined (1.12.2 prospecting) */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (kind != DigTool.PICK || !level.isClientSide || !player.getOffhandItem().isEmpty())
			return InteractionResultHolder.pass(stack);
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
		if (hit.getType() != HitResult.Type.BLOCK)
			return InteractionResultHolder.pass(stack);
		BlockState state = level.getBlockState(hit.getBlockPos());
		if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE))
			return InteractionResultHolder.pass(stack);
		int tool = MaterialTools.getHarvestLevel(stack, getTier().getLevel());
		int block = MaterialTools.getRequiredLevel(state);
		player.displayClientMessage(Component.translatable(block > tool ? "prospect.cannotmine" : "prospect.canmine", tool, block)
				.withStyle(block > tool ? ChatFormatting.RED : ChatFormatting.GREEN), false);
		return InteractionResultHolder.pass(stack);
	}

	// ------------------------------------------------------------------ mining extras

	@Override
	public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner)
	{
		boolean result = super.mineBlock(stack, level, state, pos, miner);
		if (level instanceof ServerLevel server && miner instanceof ServerPlayer player && !stack.isEmpty())
		{
			switch (kind)
			{
				case HEAVY_PICK -> digAround(server, player, stack, pos, state, true);
				case HEAVY_SHOVEL -> digAround(server, player, stack, pos, state, false);
				case LUMBER ->
				{
					if (!player.isShiftKeyDown() && state.is(BlockTags.LOGS))
						fellTree(server, player, stack, pos);
				}
				case HANDPICK -> handpickDrops(server, player, stack, pos, state);
				case TROW -> trowDrops(server, player, stack, pos, state);
				default ->
				{
				}
			}
		}
		return result;
	}

	/**
	 * Heavy pick: the 3x3x3 block centred one beyond the broken one, in the direction the player looks (1.12.2 used
	 * the side facing the player up and down, digging into the air). Heavy shovel: a disc of radius 2 at the broken
	 * block's level, where nothing solid lies on top. A quarter of the extra blocks drop nothing.
	 */
	private void digAround(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos origin, BlockState originState, boolean pick)
	{
		if (!isCorrectToolForDrops(stack, originState) || !Stamina.hasFraction(player, 0.1F))
			return;
		Direction look = Direction.orderedByNearest(player)[0];
		for (BlockPos target : pick ? BlockPos.betweenClosed(origin.relative(look).offset(-1, -1, -1), origin.relative(look).offset(1, 1, 1))
				: BlockPos.betweenClosed(origin.offset(-2, 0, -2), origin.offset(2, 0, 2)))
		{
			if (target.equals(origin) || stack.isEmpty() || !Stamina.isAny(player))
				continue;
			if (!pick && target.distSqr(origin) > 2.5 * 2.5)
				continue;
			BlockState state = level.getBlockState(target);
			if (state.isAir() || !isCorrectToolForDrops(stack, state) || state.getDestroySpeed(level, target) < 0)
				continue;
			if (!pick && level.getBlockState(target.above()).isSolid())
				continue;
			breakExtra(level, player, stack, target.immutable(), state);
			Stamina.tire(player, 1F);
		}
	}

	private void breakExtra(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos pos, BlockState state)
	{
		if (!player.mayUseItemAt(pos, Direction.UP, stack))
			return;
		if (!player.isCreative() && level.random.nextFloat() * 100F >= MFRConfig.getF(MFRConfig.HEAVY_TOOL_RUIN_CHANCE))
			Block.dropResources(state, level, pos, level.getBlockEntity(pos), player, stack);
		level.destroyBlock(pos, false, player);
		stack.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
	}

	/** Logs of mods on the lumberAxeIgnoredMods list are cut one at a time (1.12.2 lumberAxeIncompatibleModList) */
	private static boolean ignoredByLumberAxe(BlockState state)
	{
		var id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock());
		return id != null && MFRConfig.LUMBER_AXE_IGNORED_MODS.get().contains(id.getNamespace());
	}

	/** Every log touching the broken one (diagonals too) within 4 blocks sideways, up to 150 (1.12.2 breakTree) */
	private void fellTree(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos start)
	{
		if (!Stamina.hasFraction(player, 0.1F) || ignoredByLumberAxe(level.getBlockState(start)))
			return;
		int maxLogs = MFRConfig.get(MFRConfig.LUMBER_AXE_MAX_LOGS);
		Queue<BlockPos> queue = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		Set<BlockPos> logs = new HashSet<>();
		for (BlockPos near : BlockPos.betweenClosed(start.offset(-1, -1, -1), start.offset(1, 1, 1)))
			if (!near.equals(start) && level.getBlockState(near).is(BlockTags.LOGS))
				queue.add(near.immutable());
		while (!queue.isEmpty() && logs.size() < maxLogs)
		{
			BlockPos pos = queue.remove();
			if (!seen.add(pos) || Math.abs(pos.getX() - start.getX()) > 4 || Math.abs(pos.getZ() - start.getZ()) > 4)
				continue;
			if (!level.getBlockState(pos).is(BlockTags.LOGS))
				continue;
			logs.add(pos);
			for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)))
				if (!seen.contains(near) && level.getBlockState(near).is(BlockTags.LOGS))
					queue.add(near.immutable());
		}
		for (BlockPos pos : logs)
		{
			if (stack.isEmpty() || !Stamina.isAny(player))
				break;
			breakExtra(level, player, stack, pos, level.getBlockState(pos));
			Stamina.tire(player, 0.5F);
		}
	}

	/** Ores: a chance of a second drop; and random finds in stone (1.12.2 ItemHandpick) */
	private void handpickDrops(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos pos, BlockState state)
	{
		boolean silk = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, stack) > 0;
		if (!silk && state.is(Tags.Blocks.ORES) && isCorrectToolForDrops(stack, state))
			// the break already dropped the ore with the handpick's own enchantments; the bonus copy uses fortune only
			// when handpickFortune is on (1.12.2)
			for (ItemStack drop : Block.getDrops(state, level, pos, null, player, MFRConfig.get(MFRConfig.HANDPICK_FORTUNE) ? stack : ItemStack.EMPTY))
				if (!(drop.getItem() instanceof net.minecraft.world.item.BlockItem) && level.random.nextFloat() * 100F < MFRConfig.getF(MFRConfig.HANDPICK_BONUS))
					drop(level, pos, drop);
		randomFinds(level, player, stack, pos, state, RandomDrops.Tool.HANDPICK, silk);
	}

	/** Gravel always gives flint; and random finds in the ground (1.12.2 ItemTrow) */
	private void trowDrops(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos pos, BlockState state)
	{
		int fortune = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack);
		if (state.is(Blocks.GRAVEL))
			drop(level, pos, new ItemStack(Items.FLINT, 1 + (fortune > 0 ? level.random.nextInt(fortune) : 0)));
		boolean silk = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, stack) > 0;
		randomFinds(level, player, stack, pos, state, RandomDrops.Tool.TROW, silk);
	}

	private void randomFinds(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos pos, BlockState state, RandomDrops.Tool tool, boolean silk)
	{
		int fortune = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack);
		int tier = MaterialHelper.getMain(stack).getTier();
		for (ItemStack find : RandomDrops.roll(tool, player, state, MaterialTools.getHarvestLevel(stack, getTier().getLevel()), fortune, silk,
				pos.getY(), level.random))
		{
			// 1.12.2: stacks of finds come out as up to the tool's tier
			if (find.getCount() > 1)
				find.setCount(Math.max(1, tier > 0 ? level.random.nextInt(tier) : 1));
			drop(level, pos, find);
		}
	}

	private static void drop(Level level, BlockPos pos, ItemStack stack)
	{
		ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
		entity.setPickUpDelay(10);
		level.addFreshEntity(entity);
	}

	// ------------------------------------------------------------------ IMaterialItem, display

	@Override
	public CustomMaterialType getMaterialType()
	{
		return custom ? CustomMaterialType.METAL_MATERIAL : CustomMaterialType.NONE;
	}

	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		if (custom)
			MaterialTools.fillMetalVariants(this, true, output);
		else
			output.accept(new ItemStack(this));
	}

	@Override
	public Component getName(ItemStack stack)
	{
		return custom ? MaterialHelper.getLocalisedName(stack, getDescriptionId(stack)) : super.getName(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, level, tooltip, flag);
		MaterialTools.addTooltip(stack, tooltip);
		if (kind != DigTool.HOE && kind != DigTool.SCYTHE)
			tooltip.add(Component.translatable("attribute.tool.digEfficiency.name", MaterialHelper.DECIMAL_FORMAT.format(getDigSpeed(stack)))
					.withStyle(ChatFormatting.GREEN));
	}
}
