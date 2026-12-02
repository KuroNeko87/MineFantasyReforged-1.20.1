/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.tool;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.item.MFRItem;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * Hammers, heavy hammers, needles, knives, saws, spanners, spoons and mallets (1.12.2 ItemHammer, ItemNeedle,
 * ItemKnife, ItemSaw, ItemSpanner, ItemBasicCraftTool). Custom ones take their tier, durability and efficiency from
 * the material in their NBT, like 1.12.2 CustomToolHelper; the stone and bone ones have fixed stats.
 * Their combat side (weapon classes, damage types) is ported with the weapons in M5.
 */
public class CrafterToolItem extends MFRItem implements IToolMFR, IMaterialItem {

	/** How a custom material sets the crafting efficiency */
	public enum Efficiency {
		/** 2 + 2 x sharpness: metal tools (1.12.2 getEfficiency) */
		SHARPNESS,
		/** 2 + 4 x hardness: wooden spoon and mallet (1.12.2 getEfficiencyForHds) */
		HARDNESS
	}

	protected final Tool tool;
	/** NONE for the fixed (stone, bone) tools */
	protected final CustomMaterialType mainType;
	protected final boolean hasHaft;
	protected final Efficiency efficiencyType;
	protected final int fixedTier;
	protected final float fixedEfficiency;
	protected final float attackDamage;
	protected final float attackSpeed;

	public CrafterToolItem(Properties properties, Tool tool, CustomMaterialType mainType, boolean hasHaft,
			Efficiency efficiencyType, int fixedTier, float fixedEfficiency, float attackDamage, float attackSpeed, MFRRarity rarity)
	{
		super(properties, rarity);
		this.tool = tool;
		this.mainType = mainType;
		this.hasHaft = hasHaft;
		this.efficiencyType = efficiencyType;
		this.fixedTier = fixedTier;
		this.fixedEfficiency = fixedEfficiency;
		this.attackDamage = attackDamage;
		this.attackSpeed = attackSpeed;
	}

	public boolean isCustom()
	{
		return mainType != CustomMaterialType.NONE;
	}

	public boolean hasHaft()
	{
		return hasHaft;
	}

	// ------------------------------------------------------------------ IToolMFR

	@Override
	public Tool getToolType(ItemStack stack)
	{
		return tool;
	}

	@Override
	public int getCrafterTier(ItemStack stack)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		return main != CustomMaterialRegistry.NONE ? main.getCrafterTier() : fixedTier;
	}

	@Override
	public float getCrafterEfficiency(ItemStack stack)
	{
		float value = fixedEfficiency;
		CustomMaterial main = MaterialHelper.getMain(stack);
		if (main != CustomMaterialRegistry.NONE)
			value = efficiencyType == Efficiency.HARDNESS ? 2F + main.getHardness() * 4F : 2F + main.getSharpness() * 2F;
		return ToolHelper.applyQuality(stack, value);
	}

	// ------------------------------------------------------------------ durability, damage

	/** Main material durability x 100, plus the haft's (1.12.2 CustomToolHelper.getMaxDamage) */
	@Override
	public int getMaxDamage(ItemStack stack)
	{
		int durability = super.getMaxDamage(stack);
		CustomMaterial main = MaterialHelper.getMain(stack);
		CustomMaterial haft = MaterialHelper.getHaft(stack);
		if (main != CustomMaterialRegistry.NONE)
			durability = (int) (main.getDurability() * 100);
		if (haft != CustomMaterialRegistry.NONE)
			durability += (int) (haft.getDurability() * 100);
		return ToolHelper.applyQuality(stack, durability);
	}

	protected float getAttackDamage(ItemStack stack)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		return attackDamage + (main != CustomMaterialRegistry.NONE && main.getType() == CustomMaterialType.METAL_MATERIAL
				? main.getSharpness() : 0F);
	}

	@Override
	public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack)
	{
		if (slot != EquipmentSlot.MAINHAND || attackDamage <= 0)
			return super.getAttributeModifiers(slot, stack);
		return ImmutableMultimap.of(
				Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Tool modifier", getAttackDamage(stack), AttributeModifier.Operation.ADDITION),
				Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Tool modifier", attackSpeed, AttributeModifier.Operation.ADDITION));
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker)
	{
		if (attackDamage > 0)
			stack.hurtAndBreak(1, attacker, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		return true;
	}

	/** Saws cut wood, knives Farmer's Delight's knife blocks when it's installed; the rest mine nothing faster than a fist */
	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state)
	{
		if (tool == Tool.SAW && state.is(BlockTags.MINEABLE_WITH_AXE))
			return getCrafterEfficiency(stack);
		if (cutsForFarmersDelight(state))
			return getCrafterEfficiency(stack);
		return super.getDestroySpeed(stack, state);
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state)
	{
		return cutsForFarmersDelight(state) || super.isCorrectToolForDrops(stack, state);
	}

	private boolean cutsForFarmersDelight(BlockState state)
	{
		return tool == Tool.KNIFE && state.is(minefantasy.mfr.compat.farmersdelight.FarmersDelightCompat.MINEABLE_WITH_KNIFE)
				&& minefantasy.mfr.compat.farmersdelight.FarmersDelightCompat.active();
	}

	/** Knives answer Farmer's Delight's knife actions when it's installed (I3) */
	@Override
	public boolean canPerformAction(ItemStack stack, net.minecraftforge.common.ToolAction action)
	{
		if (tool == Tool.KNIFE && (action == minefantasy.mfr.compat.farmersdelight.FarmersDelightCompat.KNIFE_DIG
				|| action == minefantasy.mfr.compat.farmersdelight.FarmersDelightCompat.KNIFE_HARVEST)
				&& minefantasy.mfr.compat.farmersdelight.FarmersDelightCompat.active())
			return true;
		return super.canPerformAction(stack, action);
	}

	@Override
	public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner)
	{
		if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0F && (tool == Tool.SAW || cutsForFarmersDelight(state)))
			stack.hurtAndBreak(1, miner, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		return true;
	}

	/** Main material enchantability (1.12.2 getItemEnchantability) */
	@Override
	public int getEnchantmentValue(ItemStack stack)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		return main != CustomMaterialRegistry.NONE ? main.getEnchantability() : 5;
	}

	// ------------------------------------------------------------------ IMaterialItem

	@Override
	public CustomMaterialType getMaterialType()
	{
		return mainType;
	}

	/** One per material; metal tools get an oak haft (1.12.2 constructWithDefaultWood) */
	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		if (!isCustom())
		{
			output.accept(new ItemStack(this));
			return;
		}
		for (CustomMaterial material : CustomMaterialRegistry.getList(mainType))
		{
			if (material.getIngredient().isEmpty())
				continue;
			ItemStack stack = MaterialHelper.construct(this, material.getName());
			if (hasHaft)
				MaterialHelper.setMaterial(stack, MaterialHelper.SLOT_HAFT, "oak_wood");
			output.accept(stack);
		}
	}

	// ------------------------------------------------------------------ display

	@Override
	public Component getName(ItemStack stack)
	{
		return isCustom() ? MaterialHelper.getLocalisedName(stack, getDescriptionId(stack)) : super.getName(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, level, tooltip, flag);
		CustomMaterial haft = MaterialHelper.getHaft(stack);
		if (haft != CustomMaterialRegistry.NONE)
			tooltip.add(Component.translatable("item.minefantasyreforged.mod_haft", MaterialHelper.getMaterialName(haft))
					.withStyle(ChatFormatting.GOLD));
		ToolHelper.addCrafterLines(stack, tooltip);
		ToolHelper.addCraftLines(stack, tooltip);
	}
}
