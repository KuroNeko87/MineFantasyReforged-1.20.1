/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gadget;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.item.MFRItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * A filled syringe (1.12.2 ItemSyringe): an empty syringe and a potion in the crafting grid make one. Right-click
 * to inject yourself (then a cooldown), or stab a creature with it; either way the empty syringe comes back.
 */
public class SyringeItem extends MFRItem implements minefantasy.mfr.item.IMaterialItem {

	public SyringeItem(Properties properties)
	{
		super(properties.stacksTo(16));
	}

	private static void inject(LivingEntity target, ItemStack syringe)
	{
		for (MobEffectInstance effect : PotionUtils.getMobEffects(syringe))
			if (!target.hasEffect(effect.getEffect()) || target instanceof Player)
			{
				if (effect.getEffect().isInstantenous())
					effect.getEffect().applyInstantenousEffect(null, null, target, effect.getAmplifier(), 1D);
				else
					target.addEffect(new MobEffectInstance(effect));
				target.playSound(SoundEvents.GENERIC_DRINK, 1F, 2F);
				target.playSound(MFRSounds.HIT_BLADE_METAL.get(), 1F, 1.5F);
			}
	}

	/** Uses one up and hands back an empty syringe */
	private static ItemStack empty(ItemStack syringe, LivingEntity user)
	{
		if (user instanceof Player player && player.getAbilities().instabuild)
			return syringe;
		syringe.shrink(1);
		ItemStack empty = new ItemStack(MFRItems.SYRINGE_EMPTY.get());
		if (syringe.isEmpty())
			return empty;
		if (!(user instanceof Player player) || !player.getInventory().add(empty))
			user.spawnAtLocation(empty);
		return syringe;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		player.getCooldowns().addCooldown(this, MFRConfig.get(MFRConfig.SYRINGE_COOLDOWN));
		if (!level.isClientSide)
			inject(player, stack);
		return InteractionResultHolder.sidedSuccess(empty(stack, player), level.isClientSide);
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker)
	{
		if (!attacker.level().isClientSide)
			inject(target, stack);
		ItemStack left = empty(stack, attacker);
		if (left != stack)
			attacker.setItemInHand(InteractionHand.MAIN_HAND, left);
		return true;
	}

	@Override
	public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot)
	{
		if (slot != EquipmentSlot.MAINHAND)
			return super.getDefaultAttributeModifiers(slot);
		return ImmutableMultimap.of(Attributes.ATTACK_SPEED,
				new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -3.2D, AttributeModifier.Operation.ADDITION));
	}

	/** "Healing Syringe": named after the potion's first effect */
	@Override
	public Component getName(ItemStack stack)
	{
		List<MobEffectInstance> effects = PotionUtils.getMobEffects(stack);
		Component potion = effects.isEmpty()
				? Component.translatable(PotionUtils.getPotion(stack).getName("item.minecraft.potion.effect."))
				: effects.get(0).getEffect().getDisplayName();
		return Component.empty().append(potion).append(Component.translatable(getDescriptionId(stack)));
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		PotionUtils.addPotionTooltip(stack, tooltip, 1F);
	}

	@Override
	public minefantasy.mfr.material.CustomMaterialType getMaterialType()
	{
		return minefantasy.mfr.material.CustomMaterialType.NONE;
	}

	/** One per potion (1.12.2 getSubItems) */
	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		for (Potion potion : BuiltInRegistries.POTION)
			if (potion != Potions.EMPTY)
				output.accept(PotionUtils.setPotion(new ItemStack(this), potion));
	}
}
