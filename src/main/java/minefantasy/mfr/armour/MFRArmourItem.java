/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.armour;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.tool.MaterialTools;
import minefantasy.mfr.tool.ToolHelper;
import minefantasy.mfr.weapon.CombatEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * MFR armour (1.12.2 ItemArmourBaseMFR, ItemArmourMFR, ItemCustomArmour, ItemClothing). It gives no vanilla armour
 * points: {@link ArmourEvents} takes a share of each blow per piece from its rating, its design's resistance to the
 * blow's cutting/blunt/piercing make-up and its condition. Metal armour (scale, chain, splint, plate) is forged from any
 * metal, which sets its rating (hardness), durability, weight (density) and colour; leather armour has fixed stats.
 * Everything can be dyed.
 */
public class MFRArmourItem extends ArmorItem implements DyeableLeatherItem, IMaterialItem {

	/** Shared material: no vanilla defence, durability comes from {@link #getMaxDamage(ItemStack)} */
	public static final ArmorMaterial NO_ARMOUR = new ArmorMaterial() {
		@Override
		public int getDurabilityForType(Type type)
		{
			return 100;
		}

		@Override
		public int getDefenseForType(Type type)
		{
			return 0;
		}

		@Override
		public int getEnchantmentValue()
		{
			return 0;
		}

		@Override
		public SoundEvent getEquipSound()
		{
			return SoundEvents.ARMOR_EQUIP_GENERIC;
		}

		@Override
		public Ingredient getRepairIngredient()
		{
			return Ingredient.EMPTY;
		}

		@Override
		public String getName()
		{
			return MineFantasyReforged.MOD_ID + ":mfr_armour";
		}

		@Override
		public float getToughness()
		{
			return 0F;
		}

		@Override
		public float getKnockbackResistance()
		{
			return 0F;
		}
	};

	/** 1.12.2 iron's armour rating, for metal armour that has no material */
	private static final float DEFAULT_METAL_RATING = 2.5F;
	public static final int LEATHER_COLOUR = 10511680;

	private final ArmourDesign design;
	/** standard, ornate or dragonforged for metal armour, null for leather */
	@Nullable
	private final String craftDesign;
	@Nullable
	private final LeatherArmour leather;
	private final String texture;
	private final float ratingModifier;

	/** Metal armour; texture e.g. "chain_layer_1" */
	public MFRArmourItem(Properties properties, Type type, ArmourDesign design, String craftDesign, String texture, float ratingModifier)
	{
		super(NO_ARMOUR, type, properties);
		this.design = design;
		this.craftDesign = craftDesign;
		this.leather = null;
		this.texture = craftDesign + "_" + texture;
		this.ratingModifier = ratingModifier;
	}

	/** Leather armour and clothing */
	public MFRArmourItem(Properties properties, Type type, LeatherArmour leather)
	{
		super(NO_ARMOUR, type, properties);
		this.design = leather.getDesign();
		this.craftDesign = null;
		this.leather = leather;
		this.texture = leather.getTexture() + (type == Type.LEGGINGS ? "_layer_2" : "_layer_1");
		this.ratingModifier = 1F;
	}

	public ArmourDesign getDesign()
	{
		return design;
	}

	public boolean isCustom()
	{
		return leather == null;
	}

	@Nullable
	public String getCraftDesign()
	{
		return craftDesign;
	}

	/** Share of a suit this piece is: helmet and boots 0.2, chest and legs 0.3 (1.12.2 ArmourCalculator.sizes) */
	public float getSize()
	{
		return ArmourCalculator.getSize(getEquipmentSlot());
	}

	// ------------------------------------------------------------------ stats

	/** Armour rating before damage types and condition (1.12.2 getProtectionRatio) */
	public float getProtection(ItemStack stack)
	{
		if (leather != null)
			return leather.getRating() * design.getProtection();
		CustomMaterial material = MaterialHelper.getMain(stack);
		float rating = material != CustomMaterialRegistry.NONE ? material.getHardness() : DEFAULT_METAL_RATING;
		return rating * design.getProtection() * ratingModifier;
	}

	/** Resistance to cutting (0), blunt (1) or piercing (2): the design's, times the metal's */
	public float getTrait(ItemStack stack, int type)
	{
		float value = design.getTrait(type);
		CustomMaterial material = MaterialHelper.getMain(stack);
		if (material != CustomMaterialRegistry.NONE)
			value *= material.getArmourProtection(type);
		return value;
	}

	/** kg of a whole suit of this before density (1.12.2 armourWeight) */
	public float getSuitWeight()
	{
		return design.getWeight() * (leather != null ? leather.getWeight() : 1F);
	}

	/** kg (1.12.2 getPieceWeight) */
	public float getPieceWeight(ItemStack stack)
	{
		float weight = getSuitWeight() * getSize();
		CustomMaterial material = MaterialHelper.getMain(stack);
		if (leather == null && material != CustomMaterialRegistry.NONE)
			weight *= material.getDensity();
		return weight;
	}

	public ArmourDesign.WeightClass getWeightClass()
	{
		return design.getWeightClass();
	}

	/** Percent of fire damage this piece's share keeps out (1.12.2 getFireResistance) */
	public float getFireResistance(ItemStack stack)
	{
		CustomMaterial material = MaterialHelper.getMain(stack);
		return leather == null && material != CustomMaterialRegistry.NONE ? material.getFireResistance() * design.getProtection() : 0F;
	}

	/** Percent of magic damage this piece's share keeps out (1.12.2 getMagicResistance) */
	public float getMagicResistance(ItemStack stack)
	{
		CustomMaterial material = MaterialHelper.getMain(stack);
		return leather == null && material != CustomMaterialRegistry.NONE ? material.getResistance() : 0F;
	}

	/**
	 * Ornate armour guards better against the unholy, dragonforged against dragons, silver against the unholy (1.12.2
	 * ItemCustomArmour.getSpecialModifier)
	 */
	public float getBaneModifier(ItemStack stack, @Nullable Entity attacker)
	{
		if (!(attacker instanceof LivingEntity living))
			return 1F;
		float modifier = 1F;
		if ("dragonforged".equals(craftDesign) && CombatEvents.isDragon(living))
			modifier *= CombatEvents.DRAGON_BANE;
		if ("ornate".equals(craftDesign) && CombatEvents.isUnholy(living))
			modifier *= CombatEvents.ORNATE_BANE;
		CustomMaterial material = MaterialHelper.getMain(stack);
		if (material != CustomMaterialRegistry.NONE && material.getName().equalsIgnoreCase("silver") && CombatEvents.isUnholy(living))
			modifier *= CombatEvents.UNHOLY_BANE;
		return modifier;
	}

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		int durability;
		CustomMaterial material = MaterialHelper.getMain(stack);
		if (leather != null)
		{
			float base = leather.getDurability() * design.getDurability() / 2F;
			durability = (int) (base / 2F + base / 2F * getSize() / ArmourCalculator.getSize(EquipmentSlot.CHEST));
		}
		else if (material != CustomMaterialRegistry.NONE)
			durability = (int) (material.getDurability() * 250F * design.getDurability() / 2F);
		else
			durability = (int) (500 * design.getDurability() / 2F);
		return ToolHelper.applyQuality(stack, Math.max(1, durability));
	}

	/** Only MFR's own wear counts; vanilla's flat wear per hit is replaced by {@link ArmourEvents} */
	@Override
	public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<T> onBroken)
	{
		return ArmourCalculator.isApplyingWear() ? amount : 0;
	}

	@Override
	public int getEnchantmentValue(ItemStack stack)
	{
		return leather != null ? leather.getEnchantability() : MaterialTools.getEnchantability(stack, 10);
	}

	@Override
	public int getEnchantmentValue()
	{
		return leather != null ? leather.getEnchantability() : 10;
	}

	@Override
	public boolean isValidRepairItem(ItemStack stack, ItemStack repair)
	{
		return false;
	}

	@Override
	public Rarity getRarity(ItemStack stack)
	{
		return leather != null ? MaterialHelper.getRarity(stack, leather.getRarity())
				: MaterialHelper.getRarity(stack, minefantasy.mfr.material.MFRRarity.COMMON);
	}

	@Override
	public SoundEvent getEquipSound()
	{
		if (leather != null)
			return SoundEvents.ARMOR_EQUIP_LEATHER;
		return design == ArmourDesign.CHAINMAIL ? SoundEvents.ARMOR_EQUIP_CHAIN : SoundEvents.ARMOR_EQUIP_IRON;
	}

	/** No vanilla armour points or toughness (the protection is MFR's own) */
	@Override
	@SuppressWarnings("deprecation")
	public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot)
	{
		return ImmutableMultimap.of();
	}

	// ------------------------------------------------------------------ colour

	/** Dye if dyed, else the metal's colour (leather: the vanilla leather brown) */
	@Override
	public int getColor(ItemStack stack)
	{
		if (hasCustomColor(stack))
			return DyeableLeatherItem.super.getColor(stack);
		if (leather != null)
			return LEATHER_COLOUR;
		CustomMaterial material = MaterialHelper.getMain(stack);
		return material != CustomMaterialRegistry.NONE ? material.getColour() : 0xFFFFFF;
	}

	/** Item icon: metal armour's base layer takes the metal (or dye), leather's only a dye */
	public int getIconColour(ItemStack stack, int tint)
	{
		if (tint != 0)
			return 0xFFFFFF;
		if (leather != null)
			return hasCustomColor(stack) ? getColor(stack) : 0xFFFFFF;
		return getColor(stack);
	}

	/**
	 * Worn texture. The base layer (type null) is tinted with {@link #getColor}: metal armour's base plates, leather's
	 * cloth; the overlay is drawn as is: metal armour's detail, leather's leather (1.12.2 getArmourTextureName)
	 */
	@Override
	public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type)
	{
		String base;
		if (leather == null)
		{
			base = MineFantasyReforged.MOD_ID + ":textures/models/armour/custom/" + craftDesign + "/" + texture;
			return base + (type == null ? ".png" : "_detail.png");
		}
		String folder = design == ArmourDesign.PADDING ? "padding" : design == ArmourDesign.CLOTH ? "clothing" : "leather";
		base = MineFantasyReforged.MOD_ID + ":textures/models/armour/" + folder + "/" + texture;
		return base + (type == null ? "_cloth.png" : ".png");
	}

	// ------------------------------------------------------------------ IMaterialItem, display

	@Override
	public CustomMaterialType getMaterialType()
	{
		return leather == null ? CustomMaterialType.METAL_MATERIAL : CustomMaterialType.NONE;
	}

	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		if (leather == null)
			MaterialTools.fillMetalVariants(this, false, output);
		else
			output.accept(new ItemStack(this));
	}

	@Override
	public Component getName(ItemStack stack)
	{
		return leather == null ? MaterialHelper.getLocalisedName(stack, getDescriptionId(stack)) : super.getName(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, level, tooltip, flag);
		MaterialTools.addTooltip(stack, tooltip);
		float mass = getPieceWeight(stack);
		if (mass > 0 && minefantasy.mfr.config.MFRConfig.showWeight())
			tooltip.add(MaterialHelper.getWeightString(mass));
	}
}
