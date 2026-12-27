/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.food;

import minefantasy.mfr.item.MFRItem;
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.weapon.CombatEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Bandages (1.12.2 ItemBandage). Hold right-click for 5 seconds to heal yourself, or sneak and right-click someone
 * repeatedly to bandage them; it also stops an injury's limp. Not while burning or just hurt. First aid research works
 * a third faster and the doctor research heals half as much again.
 */
public class BandageItem extends MFRItem {

	private static final String PROGRESS = "MF_Bandage_progress";
	private static final int USE_TICKS = 100;
	private final float healPower;

	public BandageItem(Properties properties, float healPower)
	{
		super(properties.stacksTo(16), healPower <= 5F ? MFRRarity.POOR : MFRRarity.COMMON);
		this.healPower = healPower;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (!player.isShiftKeyDown() && canHeal(player))
		{
			player.startUsingItem(hand);
			return InteractionResultHolder.consume(stack);
		}
		return InteractionResultHolder.fail(stack);
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack)
	{
		return UseAnim.BLOCK;
	}

	@Override
	public int getUseDuration(ItemStack stack)
	{
		return USE_TICKS;
	}

	@Override
	public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining)
	{
		if (!canHeal(user) && !level.isClientSide)
		{
			user.stopUsingItem();
			return;
		}
		if (remaining % 5 == 0)
			user.playSound(SoundEvents.WOOL_BREAK, 1F, 0.005F);
		if (user instanceof Player player && GridRecipe.knowsResearch(player, "first_aid") && remaining == USE_TICKS / 3)
		{
			heal(player, player, stack);
			player.stopUsingItem();
		}
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user)
	{
		if (user instanceof Player player)
			heal(player, player, stack);
		return stack;
	}

	/** Sneak and right-click again and again to bandage someone else */
	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity patient, InteractionHand hand)
	{
		if (!player.isShiftKeyDown())
			return InteractionResult.PASS;
		patient.playSound(SoundEvents.WOOL_BREAK, 1F, 0.005F);
		player.swing(hand);
		if (player.level().isClientSide)
			return InteractionResult.SUCCESS;
		int progress = patient.getPersistentData().getInt(PROGRESS) + (GridRecipe.knowsResearch(player, "first_aid") ? 4 : 1);
		if (progress >= 4 * 5)
		{
			patient.getPersistentData().remove(PROGRESS);
			heal(player, patient, player.getItemInHand(hand));
		}
		else
			patient.getPersistentData().putInt(PROGRESS, progress);
		return InteractionResult.CONSUME;
	}

	private void heal(Player player, LivingEntity patient, ItemStack stack)
	{
		if (player.level().isClientSide || !canHeal(patient))
			return;
		patient.level().playSound(null, patient.blockPosition(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1F, 3F);
		float power = healPower;
		if (GridRecipe.knowsResearch(player, "doctor"))
			power *= 1.5F;
		patient.heal(power);
		patient.getPersistentData().remove(CombatEvents.INJURED);
		if (!player.getAbilities().instabuild)
			stack.shrink(1);
	}

	private static boolean canHeal(LivingEntity patient)
	{
		return patient.invulnerableTime <= 0 && !patient.isOnFire()
				&& (patient.getHealth() <= patient.getMaxHealth() - 1F || patient.getPersistentData().getInt(CombatEvents.INJURED) > 0);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		tooltip.add(Component.translatable("item.bandage_heal_amount", healPower / 2F).withStyle(ChatFormatting.GRAY));
		super.appendHoverText(stack, level, tooltip, flag);
	}
}
