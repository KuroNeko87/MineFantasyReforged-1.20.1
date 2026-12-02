/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Extra and changed mob drops (1.12.2 MFREventHandler tryDropItems / onDeath / dropBook): rawhide by animal size
 * instead of leather, wolf and horse meat, guts, more feathers, skill books from witches, villagers and zombies, loot
 * sacks from zombie knights and brutes, no arrows from sword skeletons, and the optional hunting rules (knife kills
 * only, one meat each).
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class MobDrops {

	/** Set on an animal whose killing blow came from a knife (1.12.2 hunterKill) */
	public static final String HUNTER_KILL_TAG = "hunterKill";

	private MobDrops() {}

	@SubscribeEvent
	public static void onDeath(LivingDeathEvent event)
	{
		LivingEntity dead = event.getEntity();
		if (dead.level().isClientSide)
			return;
		if (event.getSource().getEntity() instanceof LivingEntity hunter
				&& ToolHelper.getToolType(hunter.getMainHandItem()) == Tool.KNIFE)
			dead.getPersistentData().putBoolean(HUNTER_KILL_TAG, true);
	}

	@SubscribeEvent
	public static void onDrops(LivingDropsEvent event)
	{
		LivingEntity dropper = event.getEntity();
		if (dropper.level().isClientSide)
			return;
		int looting = event.getLootingLevel();
		var random = dropper.getRandom();
		dropBook(event, dropper);
		if (dropper instanceof Chicken)
			drop(event, new ItemStack(Items.FEATHER, 1 + random.nextInt(looting + 4)));
		if (dropper.getPersistentData().contains(MobUpgrader.LOOT_SACK_TAG))
		{
			int id = dropper.getPersistentData().getInt(MobUpgrader.LOOT_SACK_TAG);
			Item sack = id == 0 ? MFRItems.LOOT_SACK_COMMON.get() : id == 1 ? MFRItems.LOOT_SACK_VALUABLE.get() : MFRItems.LOOT_SACK_EXQUISITE.get();
			drop(event, new ItemStack(sack));
		}
		if (dropper instanceof AgeableMob && dropper.getMobType() != MobType.UNDEAD && random.nextFloat() * (1 + looting) < 0.05F)
			drop(event, new ItemStack(MFRItems.GUTS.get()));
		boolean hunted = dropper.getPersistentData().contains(HUNTER_KILL_TAG);
		if (isGame(dropper))
		{
			if (MFRConfig.HUNTER_KNIFE.get() && !hunted)
			{
				event.setCanceled(true);
				return;
			}
			if (MFRConfig.LESS_HUNT.get())
				lessMeat(event, dropper);
		}
		boolean burning = dropper.isOnFire();
		if (dropper instanceof Horse)
			meat(event, dropper, burning ? MFRItems.HORSE_COOKED.get() : MFRItems.HORSE_RAW.get());
		if (dropper.getType() == EntityType.WOLF)
			meat(event, dropper, burning ? MFRItems.WOLF_COOKED.get() : MFRItems.WOLF_RAW.get());
		dropHide(event, dropper, hunted);
		if (dropper instanceof Skeleton skeleton && !(skeleton.getMainHandItem().getItem() instanceof BowItem))
			event.getDrops().removeIf(item -> item.getItem().is(Items.ARROW));
	}

	/** 1.12.2 IAnimals and not IMob: what the hunting options apply to */
	private static boolean isGame(LivingEntity entity)
	{
		return (entity instanceof Animal || entity instanceof WaterAnimal) && !(entity instanceof Enemy);
	}

	private static void meat(LivingDropsEvent event, LivingEntity dropper, Item meat)
	{
		int looting = event.getLootingLevel();
		int count = MFRConfig.LESS_HUNT.get() ? 1 + dropper.getRandom().nextInt(looting + 1) : dropper.getRandom().nextInt(3 + looting);
		if (count > 0)
			drop(event, new ItemStack(meat, count));
	}

	/** One of each food item, more only with looting (1.12.2 alterDrops) */
	private static void lessMeat(LivingDropsEvent event, LivingEntity dropper)
	{
		List<Item> seen = new ArrayList<>();
		List<ItemStack> meats = new ArrayList<>();
		for (Iterator<ItemEntity> it = event.getDrops().iterator(); it.hasNext(); )
		{
			ItemStack drop = it.next().getItem();
			if (!drop.isEdible())
				continue;
			it.remove();
			if (seen.contains(drop.getItem()))
				continue;
			seen.add(drop.getItem());
			int count = event.getLootingLevel() > 0 ? dropper.getRandom().nextInt(event.getLootingLevel() + 1) : 1;
			if (count > 0)
				meats.add(drop.copyWithCount(count));
		}
		for (ItemStack meat : meats)
			drop(event, meat);
	}

	/** Leather becomes rawhide sized by the animal (1.12.2 dropLeather) */
	private static void dropHide(LivingDropsEvent event, LivingEntity mob, boolean hunted)
	{
		if (!MFRConfig.DROP_RAWHIDE.get())
			return;
		boolean dropHide = mob instanceof Cow || mob instanceof Pig || mob instanceof Sheep || mob instanceof Horse
				|| mob.getType() == EntityType.WOLF;
		if (event.getDrops().removeIf(item -> item.getItem().is(Items.LEATHER)))
			dropHide = true;
		Item hide = hideFor(mob);
		if (dropHide && hide != null && !(MFRConfig.HUNTER_KNIFE.get() && !hunted))
			drop(event, new ItemStack(hide));
	}

	private static Item hideFor(LivingEntity mob)
	{
		Item[] hides = {MFRItems.RAWHIDE_SMALL.get(), MFRItems.RAWHIDE_MEDIUM.get(), MFRItems.RAWHIDE_LARGE.get()};
		int size = hideSize(mob);
		if (mob.isBaby())
			size--;
		if (size <= 0)
			return null;
		return hides[Math.min(size, hides.length) - 1];
	}

	private static int hideSize(LivingEntity mob)
	{
		// 1.12.2 matched class names, so mooshrooms fell through to the size rule
		if ((mob.getType() == EntityType.COW) || mob instanceof Horse)
			return 3;
		if (mob instanceof Sheep)
			return 2;
		if (mob instanceof Pig)
			return 1;
		int size = (int) (mob.getBbWidth() + mob.getBbHeight() + 1);
		if (size <= 1)
			return 0;
		if (size == 2)
			return 1;
		return size <= 4 ? 2 : 3;
	}

	/** Witches always, villagers one in five and zombies one in twenty five (1.12.2 dropBook) */
	private static void dropBook(LivingDropsEvent event, LivingEntity dead)
	{
		var random = dead.getRandom();
		Item book = null;
		float chance = random.nextFloat();
		if (dead instanceof Witch)
			book = chance > 0.75F ? MFRItems.SKILLBOOK_ENGINEERING.get() : MFRItems.SKILLBOOK_PROVISIONING.get();
		else if ((dead instanceof Villager && random.nextInt(5) == 0) || (dead instanceof Zombie && random.nextInt(25) == 0))
			book = chance > 0.9F ? MFRItems.SKILLBOOK_ENGINEERING.get() : chance > 0.6F ? MFRItems.SKILLBOOK_ARTISANRY.get()
					: chance > 0.3F ? MFRItems.SKILLBOOK_CONSTRUCTION.get() : MFRItems.SKILLBOOK_PROVISIONING.get();
		if (book != null)
			drop(event, new ItemStack(book));
	}

	private static void drop(LivingDropsEvent event, ItemStack stack)
	{
		LivingEntity entity = event.getEntity();
		ItemEntity item = new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), stack);
		item.setDefaultPickUpDelay();
		event.getDrops().add(item);
	}
}
