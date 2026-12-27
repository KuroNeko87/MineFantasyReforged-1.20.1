/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.heating;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A heated item (1.12.2 ItemHeated, "hot_item"). The real item is kept in NBT; its name, rarity and tooltip show
 * through, and the client draws its model tinted by the heat. It cools a degree every 4 seconds in an inventory,
 * faster on the ground, and at once in water. Right-click water to quench it by hand (damages tools).
 */
public class HotItem extends Item {

	public HotItem(Properties properties)
	{
		super(properties);
	}

	@Override
	public Component getName(ItemStack stack)
	{
		ItemStack contents = Heatable.getContents(stack);
		return Component.translatable("prefix.hotitem.name", contents.isEmpty() ? super.getName(stack) : contents.getHoverName());
	}

	@Override
	public Rarity getRarity(ItemStack stack)
	{
		ItemStack contents = Heatable.getContents(stack);
		return contents.isEmpty() ? Rarity.COMMON : contents.getRarity();
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		ItemStack contents = Heatable.getContents(stack);
		if (!contents.isEmpty())
			contents.getItem().appendHoverText(contents, level, tooltip, flag);
		if (Heatable.showsTemperature(stack))
		{
			tooltip.add(Component.literal(Heatable.getTemperature(stack) + "°C"));
			int stage = Heatable.getStage(stack);
			if (stage == 1)
				tooltip.add(Component.translatable("state.workable").withStyle(ChatFormatting.YELLOW));
			else if (stage == 2)
				tooltip.add(Component.translatable("state.unstable").withStyle(ChatFormatting.RED));
		}
	}

	/** Cools one degree every 80 ticks in an inventory (1.12.2 onUpdate) */
	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected)
	{
		if (level.isClientSide || level.getGameTime() % 80 != 0)
			return;
		Heatable.setTemperature(stack, Heatable.getTemperature(stack) - 1);
		if (Heatable.getTemperature(stack) <= 0 && entity instanceof Player player)
			replace(player, stack, Heatable.cool(stack));
	}

	/**
	 * Swaps this very stack for its cooled item wherever it is. The slot number inventoryTick gets counts within the
	 * main inventory, armour or off hand separately, so it can't be used to find it (audit MFR-001: 1.12.2 had this
	 * bug too, cooling an off-hand item into hotbar slot 1).
	 */
	private static void replace(Player player, ItemStack stack, ItemStack cooled)
	{
		for (net.minecraft.core.NonNullList<ItemStack> list : java.util.List.of(player.getInventory().items, player.getInventory().offhand,
				player.getInventory().armor))
			for (int i = 0; i < list.size(); i++)
				if (list.get(i) == stack)
				{
					list.set(i, cooled);
					return;
				}
	}

	/** On the ground: a degree a tick, instantly cold in water (1.12.2 onEntityItemUpdate) */
	@Override
	public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity)
	{
		Level level = entity.level();
		if (level.isClientSide || (stack.getTag() != null && stack.getTag().getBoolean("bloomery")))
			return false;
		Heatable.setTemperature(stack, Heatable.getTemperature(stack) - 1);
		if (entity.isInWater())
		{
			entity.playSound(SoundEvents.GENERIC_EXTINGUISH_FIRE, 1F, 1F);
			entity.setItem(Heatable.cool(stack));
		}
		else if (Heatable.getTemperature(stack) <= 0)
			entity.setItem(Heatable.cool(stack));
		return false;
	}

	/** Quench by hand in water: half the durability goes, more in plain water (1.12.2 onItemRightClick) */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
		if (hit.getType() != HitResult.Type.BLOCK)
			return InteractionResultHolder.pass(stack);
		BlockPos pos = hit.getBlockPos();
		if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, hit.getDirection(), stack))
			return InteractionResultHolder.pass(stack);
		if (level.isClientSide)
			return Quenching.isWaterSource(level, pos) ? InteractionResultHolder.success(stack) : InteractionResultHolder.pass(stack);
		float water = Quenching.useWaterSource(level, pos);
		if (water < 0)
			return InteractionResultHolder.pass(stack);
		Quenching.effects(level, pos);
		// Bare-handed quenching always costs half the durability, plain water more (1.12.2: 50 + source hazard)
		return InteractionResultHolder.consume(Heatable.quench(stack, 50F + water));
	}
}
