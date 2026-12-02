/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.food;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;


/**
 * Food eaten in several sittings: sweetrolls (2), sandwiches (2, big ones 4), eclairs (4) (1.12.2 ItemMultiFood).
 * Each bite gives the full food; the "bites" NBT counts them and picks the item model.
 */
public class MultiFoodItem extends MFRFoodItem {

	public static final String BITES = "bites";
	private final int maxBites;

	public MultiFoodItem(FoodBuilder builder, int bites)
	{
		super(builder.stack(1));
		this.maxBites = bites;
	}

	public static int getBites(ItemStack stack)
	{
		return stack.getTag() != null ? stack.getTag().getInt(BITES) : 0;
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity)
	{
		if (!(entity instanceof Player player))
			return super.finishUsingItem(stack, level, entity);
		FoodProperties food = getFoodProperties(stack, player);
		if (food != null)
		{
			player.getFoodData().eat(food.getNutrition(), food.getSaturationModifier());
			for (var effect : food.getEffects())
				if (!level.isClientSide && effect.getFirst() != null && level.random.nextFloat() < effect.getSecond())
					player.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect.getFirst()));
		}
		level.gameEvent(player, GameEvent.EAT, player.position());
		onEaten(stack, player);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), net.minecraft.sounds.SoundEvents.PLAYER_BURP,
				net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
		if (player.getAbilities().instabuild)
			return stack;
		int bites = getBites(stack) + 1;
		if (bites >= maxBites)
			return ItemStack.EMPTY;
		stack.getOrCreateTag().putInt(BITES, bites);
		return stack;
	}

	@Override
	public boolean isBarVisible(ItemStack stack)
	{
		return getBites(stack) > 0;
	}

	@Override
	public int getBarWidth(ItemStack stack)
	{
		return Math.round(13F * (maxBites - getBites(stack)) / maxBites);
	}

	@Override
	public int getBarColor(ItemStack stack)
	{
		return 0xFFD27F;
	}
}
