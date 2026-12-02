/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.archery;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import minefantasy.mfr.client.archery.CrossbowRenderer;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.CustomMaterialType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.util.List;
import java.util.function.Consumer;

/**
 * A crossbow built at the crossbow bench from a stock, arms, an optional mod and an optional muzzle (1.12.2
 * ItemCrossbow). The parts set its power, reload time, recoil, spread, how many bolts it holds, its melee damage
 * and its scope.
 * <p>
 * Right-click and hold to load a bolt from your inventory (the reload time); with bolts loaded, right-click and
 * hold to aim and release to shoot. A repeating crossbow loads one bolt per reload: sneak-right-click to load
 * another while some are already in. 1.12.2 had a separate ammo screen; here bolts come straight from the
 * inventory, like vanilla.
 */
public class CrossbowItem extends Item implements IMaterialItem {

	private static final DecimalFormat FORMAT = new DecimalFormat("#.##");
	private static final String PARTS = "MF_CrossbowParts";
	private static final String LOADED = "MF_LoadedAmmo";
	private static final String ACTION = "MF_ActionInUse";
	private static final String RELOAD = "reload";
	private static final String FIRE = "fire";
	private static final int BASE_DURABILITY = 150;

	public CrossbowItem(Properties properties)
	{
		super(properties.durability(BASE_DURABILITY));
	}

	// ------------------------------------------------------------------ parts

	public static ItemStack build(Item crossbow, @Nullable Item stock, @Nullable Item mechanism, @Nullable Item mod, @Nullable Item muzzle)
	{
		ItemStack stack = new ItemStack(crossbow);
		CompoundTag parts = new CompoundTag();
		Item[] items = {stock, mechanism, mod, muzzle};
		for (int i = 0; i < items.length; i++)
			if (items[i] instanceof CrossbowPartItem)
				parts.putString(CrossbowPartItem.Slot.PARTS[i].getName(), ForgeRegistries.ITEMS.getKey(items[i]).toString());
		stack.getOrCreateTag().put(PARTS, parts);
		return stack;
	}

	@Nullable
	public static CrossbowPartItem getPart(ItemStack crossbow, CrossbowPartItem.Slot slot)
	{
		CompoundTag tag = crossbow.getTag();
		if (tag == null || !tag.getCompound(PARTS).contains(slot.getName()))
			return null;
		ResourceLocation id = ResourceLocation.tryParse(tag.getCompound(PARTS).getString(slot.getName()));
		return id != null && ForgeRegistries.ITEMS.getValue(id) instanceof CrossbowPartItem part ? part : null;
	}

	private static float sum(ItemStack crossbow, java.util.function.ToDoubleFunction<CrossbowPartItem> stat)
	{
		float total = 0F;
		for (CrossbowPartItem.Slot slot : CrossbowPartItem.Slot.PARTS)
		{
			CrossbowPartItem part = getPart(crossbow, slot);
			if (part != null)
				total += (float) stat.applyAsDouble(part);
		}
		return total;
	}

	/** Bolt speed and damage multiplier: the arms' power */
	public float getPower(ItemStack crossbow)
	{
		CrossbowPartItem arms = getPart(crossbow, CrossbowPartItem.Slot.MECHANISM);
		return arms != null ? arms.getPower() : 1F;
	}

	/** Seconds to load one bolt, at least half a second */
	public float getReloadTime(ItemStack crossbow)
	{
		return Math.max(0.5F, sum(crossbow, CrossbowPartItem::getSpeed));
	}

	public float getRecoil(ItemStack crossbow)
	{
		return Math.max(0F, sum(crossbow, CrossbowPartItem::getRecoil));
	}

	public float getSpread(ItemStack crossbow)
	{
		return Math.max(0F, sum(crossbow, CrossbowPartItem::getSpread));
	}

	public int getCapacity(ItemStack crossbow)
	{
		return 1 + (int) sum(crossbow, CrossbowPartItem::getCapacity);
	}

	/** Melee damage: 1, plus the muzzle's */
	public float getBash(ItemStack crossbow)
	{
		return 1F + sum(crossbow, CrossbowPartItem::getBash);
	}

	/** Scope zoom while aiming, 0 for none */
	public float getZoom(ItemStack crossbow)
	{
		CrossbowPartItem mod = getPart(crossbow, CrossbowPartItem.Slot.MOD);
		return mod != null ? mod.getZoom() : 0F;
	}

	/** Bayonets stab; anything else is a club */
	public float[] getDamageRatio(ItemStack crossbow)
	{
		CrossbowPartItem muzzle = getPart(crossbow, CrossbowPartItem.Slot.MUZZLE);
		return muzzle != null && muzzle.getBash() > 0 ? new float[] {0F, 0F, 1F} : new float[] {0F, 1F, 0F};
	}

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		return BASE_DURABILITY + (int) sum(stack, CrossbowPartItem::getDurability);
	}

	// ------------------------------------------------------------------ ammo

	public static ItemStack getLoaded(ItemStack crossbow)
	{
		CompoundTag tag = crossbow.getTag();
		return tag != null && tag.contains(LOADED) ? ItemStack.of(tag.getCompound(LOADED)) : ItemStack.EMPTY;
	}

	private static void setLoaded(ItemStack crossbow, ItemStack ammo)
	{
		if (ammo.isEmpty())
			crossbow.removeTagKey(LOADED);
		else
			crossbow.getOrCreateTag().put(LOADED, ammo.save(new CompoundTag()));
	}

	public static boolean isBolt(ItemStack stack)
	{
		return stack.getItem() instanceof MFRArrowItem arrow && arrow.getArrowType().isBolt();
	}

	/** Bolts that fit: the off hand first, then the hotbar and inventory; ones matching what is already loaded */
	private static ItemStack findAmmo(Player player, ItemStack loaded)
	{
		ItemStack offhand = player.getOffhandItem();
		if (isBolt(offhand) && (loaded.isEmpty() || ItemStack.isSameItemSameTags(offhand, loaded)))
			return offhand;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++)
		{
			ItemStack stack = player.getInventory().getItem(i);
			if (isBolt(stack) && (loaded.isEmpty() || ItemStack.isSameItemSameTags(stack, loaded)))
				return stack;
		}
		return ItemStack.EMPTY;
	}

	private static String getAction(ItemStack crossbow)
	{
		CompoundTag tag = crossbow.getTag();
		return tag != null ? tag.getString(ACTION) : "";
	}

	private static void setAction(ItemStack crossbow, String action)
	{
		crossbow.getOrCreateTag().putString(ACTION, action);
	}

	public boolean isAiming(ItemStack crossbow, LivingEntity user)
	{
		return user.isUsingItem() && user.getUseItem() == crossbow && FIRE.equals(getAction(crossbow));
	}

	// ------------------------------------------------------------------ use

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack crossbow = player.getItemInHand(hand);
		ItemStack loaded = getLoaded(crossbow);
		boolean reload = loaded.isEmpty() || player.isShiftKeyDown() && loaded.getCount() < getCapacity(crossbow);
		if (reload)
		{
			if (findAmmo(player, loaded).isEmpty())
				return InteractionResultHolder.fail(crossbow);
			setAction(crossbow, RELOAD);
		}
		else
			setAction(crossbow, FIRE);
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(crossbow);
	}

	@Override
	public int getUseDuration(ItemStack crossbow)
	{
		return RELOAD.equals(getAction(crossbow)) ? (int) (getReloadTime(crossbow) * 20F) : 72000;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack crossbow)
	{
		return RELOAD.equals(getAction(crossbow)) ? UseAnim.CROSSBOW : UseAnim.BOW;
	}

	@Override
	public void onUseTick(Level level, LivingEntity user, ItemStack crossbow, int remaining)
	{
		if (!level.isClientSide && RELOAD.equals(getAction(crossbow)) && remaining == getUseDuration(crossbow) - 5)
			level.playSound(null, user.getX(), user.getY(), user.getZ(), MFRSounds.CROSSBOW_LOAD.get(), SoundSource.PLAYERS, 1F,
					1F / (getReloadTime(crossbow) / 2F + 0.5F));
	}

	/** A full reload: one bolt goes in */
	@Override
	public ItemStack finishUsingItem(ItemStack crossbow, Level level, LivingEntity user)
	{
		if (!RELOAD.equals(getAction(crossbow)) || !(user instanceof Player player))
			return crossbow;
		setAction(crossbow, "");
		if (level.isClientSide)
			return crossbow;
		ItemStack loaded = getLoaded(crossbow);
		ItemStack ammo = findAmmo(player, loaded);
		if (ammo.isEmpty() || loaded.getCount() >= getCapacity(crossbow))
			return crossbow;
		setLoaded(crossbow, loaded.isEmpty() ? ammo.copyWithCount(1) : loaded.copyWithCount(loaded.getCount() + 1));
		boolean infinite = player.getAbilities().instabuild || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, crossbow) > 0;
		if (!infinite)
			ammo.shrink(1);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 1F, 1F);
		return crossbow;
	}

	/** Releasing the aim fires one bolt */
	@Override
	public void releaseUsing(ItemStack crossbow, Level level, LivingEntity user, int timeLeft)
	{
		if (!FIRE.equals(getAction(crossbow)))
		{
			setAction(crossbow, "");
			return;
		}
		setAction(crossbow, "");
		ItemStack loaded = getLoaded(crossbow);
		if (loaded.isEmpty() || !(loaded.getItem() instanceof MFRArrowItem boltItem))
			return;
		if (level.isClientSide)
		{
			// The kick upwards and to the side (1.12.2 recoil); the client owns the player's view
			float recoil = getRecoil(crossbow);
			user.setXRot(user.getXRot() - user.getRandom().nextFloat() * recoil);
			user.setYRot(user.getYRot() + (user.getRandom().nextFloat() - 0.5F) * recoil);
			return;
		}
		float power = getPower(crossbow);
		AbstractArrow arrow = boltItem.createArrow(level, loaded, user);
		float firepower = Math.min(1F, power);
		if (firepower >= 1F)
			arrow.setCritArrow(true);
		if (arrow instanceof MFRArrowEntity bolt)
		{
			bolt.setBow(power, "standard");
			int powerLevel = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, crossbow);
			if (powerLevel > 0)
				bolt.setPower(1F + 0.25F * powerLevel);
		}
		int punch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, crossbow);
		if (punch > 0)
			arrow.setKnockback(punch);
		if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, crossbow) > 0)
			arrow.setSecondsOnFire(100);
		boolean infinite = user instanceof Player player && (player.getAbilities().instabuild
				|| EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, crossbow) > 0);
		if (infinite)
			arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
		arrow.shootFromRotation(user, user.getXRot(), user.getYRot(), 0F, firepower * 3F, getSpread(crossbow));
		level.addFreshEntity(arrow);
		level.playSound(null, user.getX(), user.getY(), user.getZ(), MFRSounds.CROSSBOW_FIRE.get(), SoundSource.PLAYERS, 1F,
				1F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + 0.5F);
		setLoaded(crossbow, loaded.copyWithCount(loaded.getCount() - 1));
		crossbow.hurtAndBreak(1, user, u -> u.broadcastBreakEvent(u.getUsedItemHand()));
		if (user instanceof Player player)
			player.awardStat(Stats.ITEM_USED.get(this));
	}

	// ------------------------------------------------------------------ melee

	@Override
	public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack)
	{
		if (slot != EquipmentSlot.MAINHAND)
			return super.getAttributeModifiers(slot, stack);
		return ImmutableMultimap.<Attribute, AttributeModifier>builder()
				.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Crossbow bash", getBash(stack) - 1F, AttributeModifier.Operation.ADDITION))
				.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Crossbow bash", -3F, AttributeModifier.Operation.ADDITION))
				.build();
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker)
	{
		stack.hurtAndBreak(1, attacker, u -> u.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		return true;
	}

	// ------------------------------------------------------------------ display

	@Override
	public int getEnchantmentValue()
	{
		return 1;
	}

	@Override
	public CustomMaterialType getMaterialType()
	{
		return CustomMaterialType.NONE;
	}

	/** The five 1.12.2 creative presets */
	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		output.accept(build(this, MFRItems.CROSSBOW_STOCK_WOOD.get(), MFRItems.CROSSBOW_ARMS_BASIC.get(), null, null));
		output.accept(build(this, MFRItems.CROSSBOW_HANDLE_WOOD.get(), MFRItems.CROSSBOW_ARMS_LIGHT.get(), null, null));
		output.accept(build(this, MFRItems.CROSSBOW_STOCK_WOOD.get(), MFRItems.CROSSBOW_ARMS_HEAVY.get(), null, null));
		output.accept(build(this, MFRItems.CROSSBOW_STOCK_WOOD.get(), MFRItems.CROSSBOW_ARMS_BASIC.get(), MFRItems.CROSSBOW_AMMO.get(), null));
		output.accept(build(this, MFRItems.CROSSBOW_STOCK_IRON.get(), MFRItems.CROSSBOW_ARMS_ADVANCED.get(), null, MFRItems.CROSSBOW_BAYONET.get()));
	}

	/** Built from the parts: "Repeating Heavy Crossbow" (1.12.2 getItemStackDisplayName) */
	@Override
	public Component getName(ItemStack stack)
	{
		CrossbowPartItem stock = getPart(stack, CrossbowPartItem.Slot.STOCK);
		Component base = stock != null ? stock.getNamePart() : null;
		MutableComponent name = (base != null ? base : Component.translatable(getDescriptionId(stack))).copy();
		CrossbowPartItem arms = getPart(stack, CrossbowPartItem.Slot.MECHANISM);
		if (arms != null && arms.getNamePart() != null)
			name = Component.empty().append(arms.getNamePart()).append(" ").append(name);
		CrossbowPartItem mod = getPart(stack, CrossbowPartItem.Slot.MOD);
		if (mod != null && mod.getNamePart() != null)
			name = Component.empty().append(mod.getNamePart()).append(" ").append(name);
		return name;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		ItemStack loaded = getLoaded(stack);
		tooltip.add(Component.translatable("info.minefantasyreforged.crossbow.loaded", loaded.isEmpty() ? Component.literal("-") : loaded.getHoverName(),
				loaded.getCount(), getCapacity(stack)).withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("attribute.crossbow.power.name", FORMAT.format(getPower(stack))).withStyle(ChatFormatting.DARK_GREEN));
		tooltip.add(Component.translatable("attribute.crossbow.speed.name", FORMAT.format(getReloadTime(stack))).withStyle(ChatFormatting.DARK_GREEN));
		tooltip.add(Component.translatable("attribute.crossbow.recoil.name", FORMAT.format(getRecoil(stack))).withStyle(ChatFormatting.DARK_GREEN));
		tooltip.add(Component.translatable("attribute.crossbow.spread.name", FORMAT.format(getSpread(stack))).withStyle(ChatFormatting.DARK_GREEN));
		tooltip.add(Component.translatable("attribute.crossbow.capacity.name", getCapacity(stack)).withStyle(ChatFormatting.DARK_GREEN));
		if (getBash(stack) > 1F)
			tooltip.add(Component.translatable("attribute.crossbow.bash.name", FORMAT.format(getBash(stack))).withStyle(ChatFormatting.DARK_GREEN));
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer)
	{
		consumer.accept(new IClientItemExtensions() {
			@Override
			public BlockEntityWithoutLevelRenderer getCustomRenderer()
			{
				return CrossbowRenderer.getInstance();
			}
		});
	}
}
