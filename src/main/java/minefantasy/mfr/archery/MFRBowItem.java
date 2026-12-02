/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.archery;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.tool.MaterialTools;
import minefantasy.mfr.tool.ToolHelper;
import minefantasy.mfr.weapon.WeaponDesign;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.util.List;
import java.util.function.Consumer;

/**
 * A forged bow (1.12.2 ItemBowMFR, the short bow model): a wooden body with metal joints. The wood's and the metal's
 * flexibility multiply the damage of the MFR arrows it shoots; a more resistant metal takes longer to draw. Ornate
 * and dragonforged bows pass their design to the arrow (banes, setting the target alight). Vanilla arrows fly
 * slower and wider from it (common config {@code weapons}).
 */
public class MFRBowItem extends BowItem implements IMaterialItem {

	private static final DecimalFormat FORMAT = new DecimalFormat("#.##");
	/** 1.12.2 EnumBowType.SHORTBOW: one second to draw, everything else x1 */
	private static final float CHARGE_TIME = 20F;
	private static final float VELOCITY = 1F;
	private static final float SPREAD = 1F;
	private static final float DAMAGE = 1F;

	private final WeaponDesign design;
	private final MFRRarity rarity;

	public MFRBowItem(Properties properties, WeaponDesign design, MFRRarity rarity)
	{
		super(properties.durability(design == WeaponDesign.STANDARD ? 59 : 250));
		this.design = design;
		this.rarity = rarity;
	}

	public WeaponDesign getDesign()
	{
		return design;
	}

	/** Ticks to a full draw: 20, plus 5 for every 25 points of the metal's resistance (1.12.2 getMaxCharge) */
	public float getMaxCharge(ItemStack bow)
	{
		CustomMaterial metal = MaterialHelper.getMain(bow);
		return CHARGE_TIME + 5F * ((metal != CustomMaterialRegistry.NONE ? metal.getResistance() : 0F) / 25F);
	}

	/** The wood's flexibility times the metal's (1.12.2 getBowDamage) */
	public float getBowDamage(ItemStack bow)
	{
		CustomMaterial wood = MaterialHelper.getHaft(bow);
		CustomMaterial metal = MaterialHelper.getMain(bow);
		float damage = wood != CustomMaterialRegistry.NONE ? wood.getFlexibility() : 1F;
		if (metal != CustomMaterialRegistry.NONE)
			damage *= metal.getFlexibility();
		return damage * DAMAGE;
	}

	/** How far into the draw the shot is, 0 to 1 (1.12.2 ArrowHandlerMFR firepower) */
	private float getFirepower(ItemStack bow, int charge)
	{
		return Math.min(1F, getPowerForTime(charge) * 3F / getMaxCharge(bow) * 20F);
	}

	@Override
	public void releaseUsing(ItemStack bow, Level level, LivingEntity user, int timeLeft)
	{
		if (!(user instanceof Player player))
			return;
		boolean creative = player.getAbilities().instabuild;
		boolean infinity = creative || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, bow) > 0;
		ItemStack ammo = player.getProjectile(bow);
		int charge = ForgeEventFactory.onArrowLoose(bow, level, player, getUseDuration(bow) - timeLeft, !ammo.isEmpty() || infinity);
		if (charge < 0 || ammo.isEmpty() && !infinity)
			return;
		if (ammo.isEmpty())
			ammo = new ItemStack(Items.ARROW);
		if (getPowerForTime(charge) < 0.1F)
			return;
		float firepower = Math.max(0.1F, getFirepower(bow, charge));
		boolean free = creative || ammo.getItem() instanceof ArrowItem arrowItem && arrowItem.isInfinite(ammo, bow, player);

		if (!level.isClientSide)
		{
			ArrowItem arrowItem = ammo.getItem() instanceof ArrowItem item ? item : (ArrowItem) Items.ARROW;
			AbstractArrow arrow = customArrow(arrowItem.createArrow(level, ammo, player));
			int powerLevel = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, bow);
			float speed;
			float spread;
			if (arrow instanceof MFRArrowEntity mfrArrow)
			{
				if (firepower >= 1F)
					arrow.setCritArrow(true);
				mfrArrow.setFirepower(firepower);
				mfrArrow.setBow(getBowDamage(bow), design.getName());
				if (powerLevel > 0)
					mfrArrow.setPower(1F + 0.25F * powerLevel);
				speed = firepower * VELOCITY * 3F;
				spread = SPREAD;
			}
			else
			{
				// 1.12.2 ArrowHandlerVanilla: plain arrows fly half as fast and much wider, tipped and spectral ones less so
				boolean special = ammo.is(Items.TIPPED_ARROW) || ammo.is(Items.SPECTRAL_ARROW);
				spread = MFRConfig.getF(special ? MFRConfig.VANILLA_SPECIAL_ARROW_SPREAD : MFRConfig.VANILLA_ARROW_SPREAD) * SPREAD;
				speed = firepower * VELOCITY * MFRConfig.getF(special ? MFRConfig.VANILLA_SPECIAL_ARROW_FIREPOWER : MFRConfig.VANILLA_ARROW_FIREPOWER);
				if (powerLevel > 0)
					arrow.setBaseDamage(arrow.getBaseDamage() + powerLevel * 0.5D + 0.5D);
			}
			arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0F, speed, spread);
			int punch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, bow);
			if (punch > 0)
				arrow.setKnockback(punch);
			if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, bow) > 0)
				arrow.setSecondsOnFire(100);
			bow.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
			if (free || creative && (ammo.is(Items.SPECTRAL_ARROW) || ammo.is(Items.TIPPED_ARROW)))
				arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
			level.addFreshEntity(arrow);
		}

		level.playSound(null, player.getX(), player.getY(), player.getZ(), MFRSounds.BOW_FIRE.get(), SoundSource.PLAYERS, 1F,
				1F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + Math.min(charge / CHARGE_TIME, 1F) * 0.5F);
		if (!free && !creative)
		{
			ammo.shrink(1);
			if (ammo.isEmpty())
				player.getInventory().removeItem(ammo);
		}
		player.awardStat(Stats.ITEM_USED.get(this));
	}

	/** For the "pull" model property: 0 to 1 over the bow's own draw time */
	public float getPull(ItemStack bow, LivingEntity user)
	{
		return (getUseDuration(bow) - user.getUseItemRemainingTicks()) / getMaxCharge(bow);
	}

	// ------------------------------------------------------------------ materials

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		return MaterialTools.getMaxDamage(stack, super.getMaxDamage(stack));
	}

	@Override
	public int getEnchantmentValue(ItemStack stack)
	{
		return MaterialTools.getEnchantability(stack, 1);
	}

	@Override
	public boolean isValidRepairItem(ItemStack stack, ItemStack repair)
	{
		return false;
	}

	@Override
	public CustomMaterialType getMaterialType()
	{
		return CustomMaterialType.METAL_MATERIAL;
	}

	/** One per wood, with iron joints (1.12.2 getSubItems) */
	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		for (CustomMaterial wood : CustomMaterialRegistry.getList(CustomMaterialType.WOOD_MATERIAL))
			if (!wood.getIngredient().isEmpty())
				output.accept(MaterialHelper.construct(this, "iron", wood.getName()));
	}

	/** Named after its wood: "Yew Bow" (1.12.2 getSecondaryLocalisedName) */
	@Override
	public Component getName(ItemStack stack)
	{
		return Component.translatable(getDescriptionId(stack), MaterialHelper.getMaterialName(MaterialHelper.getHaft(stack)));
	}

	@Override
	public Rarity getRarity(ItemStack stack)
	{
		return MaterialHelper.getRarity(stack, rarity);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, level, tooltip, flag);
		CustomMaterial metal = MaterialHelper.getMain(stack);
		if (metal != CustomMaterialRegistry.NONE)
			tooltip.add(Component.translatable("item.minefantasyreforged.mod_joint", MaterialHelper.getMaterialName(metal))
					.withStyle(ChatFormatting.GOLD));
		ToolHelper.addCraftLines(stack, tooltip);
		tooltip.add(Component.translatable("attribute.bowPower.name", FORMAT.format(getBowDamage(stack))).withStyle(ChatFormatting.BLUE));
		tooltip.add(Component.translatable("attribute.bowDrawbackSpeed.name", FORMAT.format(getMaxCharge(stack) / 20F))
				.withStyle(ChatFormatting.GREEN));
	}
}
