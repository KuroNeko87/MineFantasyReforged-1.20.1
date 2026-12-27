/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.archery;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Method;

/**
 * 1.12.2 ConfigSpecials "Save Arrows": an arrow or bolt that hits a creature stays in it and drops with its loot.
 * (1.12.2 stored them but its drop code never ran; this does both.) Only arrows that could be picked up count, so
 * creative and Infinity shots don't multiply.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class SavedArrows {

	private static final String TAG = "MF_StuckArrows";
	private static final int MAX = 32;
	/** AbstractArrow.getPickupItem (SRG m_7941_); null when it can't be found */
	private static final Method PICKUP_ITEM = findPickupItem();
	private static boolean failureLogged;

	private static Method findPickupItem()
	{
		try
		{
			return ObfuscationReflectionHelper.findMethod(AbstractArrow.class, "m_7941_");
		}
		catch (RuntimeException e)
		{
			logFailure(e);
			return null;
		}
	}

	/** Saved arrows switch themselves off when the lookup fails: say so once instead of failing silently (R3-04) */
	private static void logFailure(Throwable cause)
	{
		if (failureLogged)
			return;
		failureLogged = true;
		MineFantasyReforged.LOG.warn("Saved arrows are disabled: AbstractArrow.getPickupItem could not be called ({}). Logged once.", cause.toString());
	}

	private SavedArrows() {}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onHurt(LivingHurtEvent event)
	{
		LivingEntity target = event.getEntity();
		if (target.level().isClientSide || !(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)
				|| arrow.pickup != AbstractArrow.Pickup.ALLOWED || !MFRConfig.get(MFRConfig.SAVE_ARROWS))
			return;
		if (PICKUP_ITEM == null)
			return;
		ItemStack stack;
		try
		{
			stack = ((ItemStack) PICKUP_ITEM.invoke(arrow)).copy();
		}
		catch (ReflectiveOperationException | RuntimeException e)
		{
			logFailure(e);
			return;
		}
		if (stack.isEmpty())
			return;
		CompoundTag data = target.getPersistentData();
		ListTag list = data.getList(TAG, Tag.TAG_COMPOUND);
		if (list.size() < MAX)
			list.add(stack.save(new CompoundTag()));
		data.put(TAG, list);
	}

	@SubscribeEvent
	public static void onDrops(LivingDropsEvent event)
	{
		LivingEntity dead = event.getEntity();
		CompoundTag data = dead.getPersistentData();
		if (!data.contains(TAG))
			return;
		for (Tag tag : data.getList(TAG, Tag.TAG_COMPOUND))
		{
			ItemStack stack = ItemStack.of((CompoundTag) tag);
			if (!stack.isEmpty())
				event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY() + 0.5D, dead.getZ(), stack));
		}
		data.remove(TAG);
	}
}
