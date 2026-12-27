/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.archery;

import minefantasy.mfr.item.MFRItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A crossbow component (1.12.2 ItemCrossbowPart): a stock, arms (the mechanism), a mod or a muzzle, each adding to
 * the finished crossbow's power, reload time, recoil, spread, capacity, melee damage, scope zoom and durability.
 * The two string items only draw the string on the crossbow.
 */
public class CrossbowPartItem extends MFRItem {

	public enum Slot {
		STOCK("stock"),
		MECHANISM("mechanism"),
		MOD("mod"),
		MUZZLE("muzzle"),
		/** Not a real slot: the strings drawn on loaded and unloaded crossbows */
		STRING("string");

		/** The ones a crossbow is built from, in the bench's slot order */
		public static final Slot[] PARTS = {STOCK, MECHANISM, MOD, MUZZLE};

		private final String name;

		Slot(String name)
		{
			this.name = name;
		}

		public String getName()
		{
			return name;
		}
	}

	private final Slot slot;
	private float power;
	private float speed;
	private float recoil;
	private float spread;
	private float bash;
	private float zoom;
	private int capacity;
	private int durability = 50;
	private boolean handCrossbow;
	/** Basic arms add nothing to the crossbow's name */
	private boolean named = true;

	public CrossbowPartItem(Properties properties, Slot slot)
	{
		super(properties);
		this.slot = slot;
	}

	public Slot getSlot()
	{
		return slot;
	}

	public CrossbowPartItem power(float value)
	{
		power = value;
		return this;
	}

	public CrossbowPartItem speed(float value)
	{
		speed = value;
		return this;
	}

	public CrossbowPartItem recoil(float value)
	{
		recoil = value;
		return this;
	}

	public CrossbowPartItem spread(float value)
	{
		spread = value;
		return this;
	}

	public CrossbowPartItem bash(float value)
	{
		bash = value;
		return this;
	}

	public CrossbowPartItem zoom(float value)
	{
		zoom = value;
		return this;
	}

	public CrossbowPartItem capacity(int value)
	{
		capacity = value;
		return this;
	}

	public CrossbowPartItem durability(int value)
	{
		durability = value;
		return this;
	}

	public CrossbowPartItem handCrossbow()
	{
		handCrossbow = true;
		return this;
	}

	public CrossbowPartItem unnamed()
	{
		named = false;
		return this;
	}

	public float getPower()
	{
		return power;
	}

	/** Seconds to reload */
	public float getSpeed()
	{
		return speed;
	}

	public float getRecoil()
	{
		return recoil;
	}

	public float getSpread()
	{
		return spread;
	}

	public float getBash()
	{
		return bash;
	}

	public float getZoom()
	{
		return zoom;
	}

	public int getCapacity()
	{
		return capacity;
	}

	public int getDurability()
	{
		return durability;
	}

	public boolean isHandCrossbow()
	{
		return handCrossbow;
	}

	/** "Heavy", "Repeating", "Hand Crossbow"... or null; muzzles never name it (1.12.2 getNameModifier) */
	@Nullable
	public Component getNamePart()
	{
		if (!named || slot == Slot.STRING || slot == Slot.MUZZLE)
			return null;
		String path = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(this).getPath();
		return Component.translatable("crosspart." + slot.getName() + "." + path);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		if (slot == Slot.STRING)
			return;
		tooltip.add(Component.translatable("crossbow.component.name").withStyle(ChatFormatting.GOLD));
		tooltip.add(Component.translatable("crossbow.component." + slot.getName()).withStyle(ChatFormatting.ITALIC));
		// 1.12.2 keys, kept as they were: item.crossbow_stock_wood.desc
		String path = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(this).getPath();
		tooltip.add(Component.translatable("item." + path + ".desc").withStyle(ChatFormatting.DARK_GRAY));
	}
}
