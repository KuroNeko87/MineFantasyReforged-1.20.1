/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.food;

import minefantasy.mfr.item.MFRItem;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.loading.FMLEnvironment;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/**
 * MFR food (1.12.2 ItemFoodMFR): hunger and saturation like vanilla food, plus stamina effects from its sugar, carbs
 * and fats ({@link FoodStats}). Fatty food delays the next MFR meal. Some leave a bowl or pot behind; snacks flagged
 * for it make you sick when eaten too many times in a row.
 */
public class MFRFoodItem extends MFRItem {

	private final Supplier<FoodStats> stats;
	private final int useTime;
	private final boolean checkRepeats;
	private final boolean curesPoison;
	@Nullable
	private final Supplier<? extends Item> returnItem;
	@Nullable
	private final String translationKey;

	public MFRFoodItem(FoodBuilder builder)
	{
		super(builder.properties(), builder.rarity);
		this.stats = builder.statsSupplier();
		this.useTime = builder.useTime;
		this.checkRepeats = builder.checkRepeats;
		this.curesPoison = builder.curesPoison;
		this.returnItem = builder.returnItem;
		this.translationKey = builder.translationKey;
	}

	/** Sandwiches share one name (1.12.2 setTranslationKey("sandwitch")) */
	@Override
	public String getDescriptionId()
	{
		return translationKey != null ? "item." + minefantasy.mfr.MineFantasyReforged.MOD_ID + "." + translationKey : super.getDescriptionId();
	}

	/** Built lazily: the fat and eat delay factors come from the config */
	public FoodStats getStats()
	{
		return stats.get();
	}

	@Override
	public int getUseDuration(ItemStack stack)
	{
		return useTime;
	}

	/** Not while the last fatty meal settles (1.12.2 onItemRightClick) */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		if (FoodData.getEatDelay(player) > 0)
			return InteractionResultHolder.fail(player.getItemInHand(hand));
		return super.use(level, player, hand);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity)
	{
		ItemStack copy = stack.copy();
		ItemStack result = super.finishUsingItem(stack, level, entity);
		if (entity instanceof Player player)
		{
			onEaten(copy, player);
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5F,
					level.random.nextFloat() * 0.1F + 0.9F);
			if (returnItem != null && !player.getAbilities().instabuild)
			{
				ItemStack container = new ItemStack(returnItem.get());
				if (result.isEmpty())
					return container;
				minefantasy.mfr.util.ItemUtil.giveOrDrop(player, container);
			}
		}
		return result;
	}

	protected void onEaten(ItemStack food, Player player)
	{
		getStats().apply(player);
		FoodData.onEaten(player, food, checkRepeats);
		if (curesPoison && !level(player).isClientSide)
			player.removeEffect(MobEffects.POISON);
	}

	private static Level level(Player player)
	{
		return player.level();
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, level, tooltip, flag);
		FoodProperties food = getFoodProperties();
		if (food != null)
			tooltip.add(Component.translatable("food.stat.hunger.name", food.getNutrition()).withStyle(ChatFormatting.GRAY));
		FoodStats stats = getStats();
		if (stats.hasEffect() && FMLEnvironment.dist.isClient())
		{
			if (Screen.hasShiftDown())
				stats.addTooltip(tooltip);
			else
				tooltip.add(Component.translatable("info.tooltip.moreinfo", "SHIFT").withStyle(ChatFormatting.DARK_GRAY));
		}
		if (curesPoison)
			tooltip.add(Component.translatable("food.stat.cure.poison").withStyle(ChatFormatting.GREEN));
	}
}
