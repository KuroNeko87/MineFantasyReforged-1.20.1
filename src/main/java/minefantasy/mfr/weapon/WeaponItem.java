/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.weapon;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.tool.MFRTiers;
import minefantasy.mfr.tool.MaterialTools;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.ToolActions;

import javax.annotation.Nullable;
import java.text.DecimalFormat;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * An MFR melee weapon (1.12.2 ItemWeaponMFR): damage from its type, design and material, held right-click to parry,
 * longer reach for polearms and heavy weapons. Combat effects live in {@link CombatEvents}.
 */
public class WeaponItem extends SwordItem implements IMaterialItem {

	private static final UUID REACH_UUID = UUID.fromString("a3e5fd8b-5f7b-4bf3-9c1e-5b8c5f0d6a11");
	private static final DecimalFormat FORMAT = new DecimalFormat("#.#");

	private final WeaponType type;
	private final WeaponDesign design;
	private final float weight;
	private final MFRRarity rarity;
	private final float baseDamage;

	/**
	 * @param weight material weight factor: 1 forged, 0.8 training, 2 stone (1.12.2 materialWeight)
	 */
	public WeaponItem(Properties properties, WeaponType type, WeaponDesign design, float weight, MFRRarity rarity)
	{
		super(tier(design), 0, type.stats().speed, properties.durability((int) (tier(design).getUses() * type.stats().durability)));
		this.type = type;
		this.design = design;
		this.weight = weight;
		this.rarity = rarity;
		this.baseDamage = design == WeaponDesign.TRAINING ? 0F : Math.max(1F, 4F + type.stats().damage + design.getDamageModifier());
	}

	private static MFRTiers tier(WeaponDesign design)
	{
		return design.isForged() ? MFRTiers.CUSTOM : design == WeaponDesign.STONE ? MFRTiers.STONE : MFRTiers.WOOD;
	}

	public WeaponType getType()
	{
		return type;
	}

	public WeaponDesign getDesign()
	{
		return design;
	}

	public boolean isTraining()
	{
		return design == WeaponDesign.TRAINING;
	}

	// ------------------------------------------------------------------ stats

	/** Base plus the head's sharpness, times the type's multiplier (1.12.2 getMeleeDamage) */
	public float getMeleeDamage(ItemStack stack)
	{
		if (type.stats().fixedMelee >= 0)
			return type.stats().fixedMelee;
		return getUnmodifiedDamage(stack) * type.stats().melee;
	}

	private float getUnmodifiedDamage(ItemStack stack)
	{
		return baseDamage + MaterialTools.getSharpness(stack, getTier().getAttackDamageBonus());
	}

	/** Lance: the most a full-speed mounted charge adds (1.12.2 getJoustDamage) */
	public float getJoustDamage(ItemStack stack)
	{
		return getUnmodifiedDamage(stack) * 2.5F;
	}

	/** Spear: added when mounted (1.12.2 getMountedDamage) */
	public float getMountedDamage()
	{
		return isTraining() ? 0F : type.stats().mounted;
	}

	/** The head's density and the haft's push the weight up (1.12.2 getWeightModifier) */
	public float getWeightModifier(ItemStack stack)
	{
		return MaterialHelper.getWeightModifier(stack, weight);
	}

	/** How much more tiring things are while holding it (1.12.2 getDecayMod: type x weight) */
	public float getDecayModifier(ItemStack stack)
	{
		return type.stats().decay * getWeightModifier(stack);
	}

	/** Daggers and katanas let you recover faster below hard difficulty (1.12.2 getRegenModifier) */
	public float getRegenModifier(LivingEntity user)
	{
		return user.level().getDifficulty().getId() < 3 ? type.stats().regen : 1F;
	}

	/** Stamina a landed hit costs (1.12.2 getStaminaDrainOnHit) */
	public float getStaminaDrainOnHit(ItemStack stack)
	{
		return 2F * type.stats().stamina * getWeightModifier(stack);
	}

	/** How far a swing throws your aim; a lance gets heavier as you tire (1.12.2 getBalance) */
	public float getBalance(LivingEntity user)
	{
		if (type == WeaponType.LANCE)
			return user instanceof Player player && minefantasy.mfr.stamina.Stamina.affects(player)
					? 2F * (1F - minefantasy.mfr.stamina.Stamina.getFraction(player)) : 0F;
		return type.stats().balance;
	}

	/** Added to the factor on the armour hit: waraxes and battleaxes -0.1, so armour stops 10% less (1.12.2 getPenetrationLevel) */
	public float getPenetration()
	{
		return type.stats().penetration;
	}

	public boolean isHeavy()
	{
		return type.stats().heavy;
	}

	/** Cutting, blunt, piercing parts of the damage; a counter attack strikes with the counter ratio */
	public float[] getDamageRatio(ItemStack stack, @Nullable LivingEntity user)
	{
		if (user != null && CombatEvents.canCounter(user, stack) == 1)
			return type.stats().counterRatio;
		if (type == WeaponType.HALBEARD && user != null && user.isSprinting())
			return WeaponType.Stats.PIERCING;
		return type.stats().ratio;
	}

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		return MaterialTools.getMaxDamage(stack, super.getMaxDamage(stack));
	}

	@Override
	@SuppressWarnings("deprecation")
	public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack)
	{
		if (slot != EquipmentSlot.MAINHAND)
			return super.getAttributeModifiers(slot, stack);
		ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
		builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", getMeleeDamage(stack),
				AttributeModifier.Operation.ADDITION));
		builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", type.stats().speed,
				AttributeModifier.Operation.ADDITION));
		// 1.12.2 ExtendedReach reached 4 blocks plus the weapon's bonus; the vanilla attack reach is 3
		if (type.stats().reach > 0)
			builder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_UUID, "Weapon reach", type.stats().reach + 1F,
					AttributeModifier.Operation.ADDITION));
		return builder.build();
	}

	@Override
	public float getDamage()
	{
		return baseDamage;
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

	/** Axes cut wood (1.12.2 iron axe speed x 0.75), blunt weapons smash 1.5x faster */
	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state)
	{
		float speed = super.getDestroySpeed(stack, state);
		if ((type == WeaponType.WARAXE || type == WeaponType.BATTLEAXE) && state.is(BlockTags.MINEABLE_WITH_AXE))
			return 4.5F;
		if (type == WeaponType.MACE || type == WeaponType.WARHAMMER)
			return speed * 1.5F;
		return speed;
	}

	@Override
	public boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker)
	{
		return type.stats().disablesShields || super.canDisableShield(stack, shield, entity, attacker);
	}

	@Override
	public boolean canPerformAction(ItemStack stack, net.minecraftforge.common.ToolAction action)
	{
		// sweep and cobweb cutting as vanilla swords, but never shield blocking: parrying is MFR's own
		return action == ToolActions.SWORD_SWEEP || action == ToolActions.SWORD_DIG;
	}

	// ------------------------------------------------------------------ parrying

	/** Hold right-click to parry, unless a shield is in the other hand (the shield blocks then) */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (!type.stats().canParry || hand != InteractionHand.MAIN_HAND || player.getOffhandItem().canPerformAction(ToolActions.SHIELD_BLOCK))
			return InteractionResultHolder.pass(stack);
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack)
	{
		return type.stats().canParry ? UseAnim.BLOCK : UseAnim.NONE;
	}

	@Override
	public int getUseDuration(ItemStack stack)
	{
		return type.stats().canParry ? 72000 : 0;
	}

	/** May something be held in the other hand (1.12.2 allowOffhand) */
	public boolean allowsOffhand(ItemStack offhand)
	{
		if (offhand.isEmpty())
			return true;
		if (type.stats().twoHanded)
			return false;
		if (type.stats().shieldOffhand)
			return offhand.canPerformAction(ToolActions.SHIELD_BLOCK);
		return true;
	}

	// ------------------------------------------------------------------ IMaterialItem, display

	@Override
	public CustomMaterialType getMaterialType()
	{
		return design.isForged() ? CustomMaterialType.METAL_MATERIAL : CustomMaterialType.NONE;
	}

	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		if (design.isForged())
			MaterialTools.fillMetalVariants(this, true, output);
		else
			output.accept(new ItemStack(this));
	}

	@Override
	public Component getName(ItemStack stack)
	{
		return design.isForged() ? MaterialHelper.getLocalisedName(stack, getDescriptionId(stack)) : super.getName(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, level, tooltip, flag);
		MaterialTools.addTooltip(stack, tooltip);
		if (type.stats().reach > 0)
			tooltip.add(Component.translatable("attribute.modifier.plus.0", FORMAT.format(type.stats().reach),
					Component.translatable("attribute.weapon.extendedReach")).withStyle(ChatFormatting.DARK_GREEN));
		if (getMountedDamage() > 0)
			tooltip.add(Component.translatable("attribute.modifier.plus.0", FORMAT.format(getMountedDamage()),
					Component.translatable("attribute.weapon.mountedBonus")).withStyle(ChatFormatting.DARK_GREEN));
		if (type == WeaponType.LANCE)
			tooltip.add(Component.translatable("attribute.modifier.plus.0", FORMAT.format(getJoustDamage(stack)),
					Component.translatable("attribute.weapon.joustDam")).withStyle(ChatFormatting.BLUE));
		if (type.stats().twoHanded)
			tooltip.add(Component.translatable("attribute.weapon.twoHanded").withStyle(ChatFormatting.GRAY));
	}
}
