/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * MineFantasy gear for vanilla monsters (1.12.2 MonsterUpgrader, audit MFR-011): forged iron weapons for zombies,
 * zombie knights in steel plate and brutes in iron mail, bronze swords for skeletons, encrusted weapons for wither
 * skeletons and obsidian ones for zombified piglins.
 * <p>
 * Runs when a mob first joins the world (not when it's loaded back from disk), after vanilla has equipped it, so a
 * zombie's iron sword can be swapped for a forged one as in 1.12.2.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class MobUpgrader {

	/** Knights and brutes drop a loot sack: 0 common, 1 valuable, 2 exquisite (1.12.2 MF_LootDrop) */
	public static final String LOOT_SACK_TAG = "MF_LootDrop";

	private static final float ZOMBIE_WEAPON_CHANCE = 10F;
	private static final float ZOMBIE_KNIGHT_CHANCE = 200F;
	private static final float ZOMBIE_BRUTE_CHANCE = 200F;
	private static final float CREEPER_JOCKEY_CHANCE = 60F;
	private static final float WITCH_RIDER_CHANCE = 100F;

	private MobUpgrader() {}

	@SubscribeEvent
	public static void onJoin(EntityJoinLevelEvent event)
	{
		if (event.loadedFromDisk() || event.getLevel().isClientSide || !(event.getEntity() instanceof Mob mob))
			return;
		int difficulty = event.getLevel().getDifficulty().getId();
		RandomSource random = mob.getRandom();
		if (MobConfig.UPGRADE_MOBS.get())
		{
			if (mob instanceof AbstractSkeleton skeleton)
				upgradeSkeleton(skeleton, random);
			else if (mob instanceof Zombie zombie)
				upgradeZombie(zombie, difficulty, random);
		}
		if (MobConfig.SPIDER_RIDERS.get() && mob instanceof Spider spider && !spider.isVehicle())
			addRider(spider, difficulty, random);
	}

	private static void upgradeSkeleton(AbstractSkeleton skeleton, RandomSource random)
	{
		if (skeleton instanceof WitherSkeleton)
			giveWeapon(skeleton, "encrusted", random.nextInt(8));
		else if (MobConfig.SWORD_SKELETONS.get() && random.nextInt(3) == 0)
			// setItemSlot makes the skeleton switch from its bow goal to melee
			giveWeapon(skeleton, "bronze", 0);
	}

	private static void upgradeZombie(Zombie zombie, int difficulty, RandomSource random)
	{
		if (zombie instanceof ZombifiedPiglin)
		{
			giveWeapon(zombie, "obsidian", random.nextInt(7));
			setBase(zombie, Attributes.ATTACK_DAMAGE, 1D);
		}
		else if (zombie.getMainHandItem().is(Items.IRON_SWORD))
		{
			giveWeapon(zombie, "iron", 0);
			setBase(zombie, Attributes.ATTACK_DAMAGE, 1D);
		}
		else
		{
			double modifier = MobConfig.ZOMBIE_WEAPON_CHANCE.get();
			modifier = difficulty >= 2 ? modifier * 2 : difficulty < 1 ? modifier / 2 : modifier;
			if (random.nextFloat() * 100F * modifier >= 100F - ZOMBIE_WEAPON_CHANCE)
			{
				giveWeapon(zombie, "iron", random.nextInt(5));
				setBase(zombie, Attributes.ATTACK_DAMAGE, 1D);
			}
		}
		if (random.nextFloat() * ZOMBIE_KNIGHT_CHANCE < difficulty)
			knight(zombie);
		else if (random.nextFloat() * ZOMBIE_BRUTE_CHANCE < difficulty)
			brute(zombie);
		else if (MobConfig.FAST_ZOMBIES.get() && !(zombie instanceof ZombifiedPiglin))
			setBase(zombie, Attributes.MOVEMENT_SPEED, 0.3D);
	}

	/** Steel greatsword and plate; nether ones are encrusted and drop a valuable loot sack */
	private static void knight(Zombie zombie)
	{
		if (zombie.isBaby())
			return;
		boolean nether = zombie instanceof ZombifiedPiglin;
		String metal = nether ? "encrusted" : "steel";
		equip(zombie, EquipmentSlot.MAINHAND, MaterialHelper.construct(MFRItems.STANDARD_GREATSWORD.get(), metal, "oak_wood"), metal);
		equip(zombie, EquipmentSlot.FEET, MaterialHelper.construct(MFRItems.STANDARD_PLATE_BOOTS.get(), metal), metal);
		equip(zombie, EquipmentSlot.LEGS, MaterialHelper.construct(MFRItems.STANDARD_PLATE_LEGGINGS.get(), metal), metal);
		equip(zombie, EquipmentSlot.CHEST, MaterialHelper.construct(MFRItems.STANDARD_PLATE_CHESTPLATE.get(), metal), metal);
		equip(zombie, EquipmentSlot.HEAD, MaterialHelper.construct(MFRItems.STANDARD_PLATE_HELMET.get(), metal), metal);
		setBase(zombie, Attributes.ATTACK_DAMAGE, 1D);
		setBase(zombie, Attributes.MOVEMENT_SPEED, 0.2D);
		zombie.getPersistentData().putInt(LOOT_SACK_TAG, nether ? 1 : 0);
	}

	/** Iron waraxe and mail; quick on its feet */
	private static void brute(Zombie zombie)
	{
		if (zombie.isBaby())
			return;
		boolean nether = zombie instanceof ZombifiedPiglin;
		String metal = nether ? "encrusted" : "iron";
		equip(zombie, EquipmentSlot.MAINHAND, MaterialHelper.construct(MFRItems.STANDARD_WARAXE.get(), metal, "oak_wood"), metal);
		equip(zombie, EquipmentSlot.FEET, MaterialHelper.construct(MFRItems.STANDARD_CHAIN_BOOTS.get(), metal), metal);
		equip(zombie, EquipmentSlot.LEGS, MaterialHelper.construct(MFRItems.STANDARD_CHAIN_LEGGINGS.get(), metal), metal);
		equip(zombie, EquipmentSlot.CHEST, MaterialHelper.construct(MFRItems.STANDARD_CHAIN_CHESTPLATE.get(), metal), metal);
		equip(zombie, EquipmentSlot.HEAD, MaterialHelper.construct(MFRItems.STANDARD_CHAIN_HELMET.get(), metal), metal);
		setBase(zombie, Attributes.ATTACK_DAMAGE, 1D);
		setBase(zombie, Attributes.MOVEMENT_SPEED, 0.35D);
		zombie.getPersistentData().putInt(LOOT_SACK_TAG, nether ? 1 : 0);
	}

	/** 1 waraxe, 2 mace, 3 dagger, 4 spear, anything else a sword */
	private static void giveWeapon(Mob mob, String metal, int type)
	{
		Item weapon = switch (type)
		{
			case 1 -> MFRItems.STANDARD_WARAXE.get();
			case 2 -> MFRItems.STANDARD_MACE.get();
			case 3 -> MFRItems.STANDARD_DAGGER.get();
			case 4 -> MFRItems.STANDARD_SPEAR.get();
			default -> MFRItems.STANDARD_SWORD.get();
		};
		equip(mob, EquipmentSlot.MAINHAND, MaterialHelper.construct(weapon, metal, "oak_wood"), metal);
	}

	/** Skips materials a pack has disabled, as 1.12.2 did */
	private static void equip(Mob mob, EquipmentSlot slot, ItemStack stack, String metal)
	{
		if (CustomMaterialRegistry.getMaterial(metal) != CustomMaterialRegistry.NONE)
			mob.setItemSlot(slot, stack);
	}

	private static void setBase(Mob mob, net.minecraft.world.entity.ai.attributes.Attribute attribute, double value)
	{
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null)
			instance.setBaseValue(value);
	}

	private static void addRider(Spider spider, int difficulty, RandomSource random)
	{
		Mob rider = null;
		if (random.nextFloat() * WITCH_RIDER_CHANCE < difficulty)
			rider = EntityType.WITCH.create(spider.level());
		else if (random.nextFloat() * CREEPER_JOCKEY_CHANCE < difficulty)
			rider = EntityType.CREEPER.create(spider.level());
		if (rider == null)
			return;
		rider.moveTo(spider.getX(), spider.getY(), spider.getZ(), spider.getYRot(), 0F);
		// joins after the spider has finished joining; a rider can't be added from inside the join event itself
		Mob mount = rider;
		spider.level().getServer().execute(() -> {
			if (spider.isAlive() && spider.level().addFreshEntity(mount))
				mount.startRiding(spider);
		});
	}
}
