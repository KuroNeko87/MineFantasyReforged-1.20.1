/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.init;

import minefantasy.mfr.archery.MFRArrowEntity;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.smoke.SmokeEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Entity types (1.12.2 MineFantasyEntities), added as their milestones arrive */
public final class MFREntities {

	public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MineFantasyReforged.MOD_ID);

	public static final RegistryObject<EntityType<SmokeEntity>> SMOKE = ENTITIES.register("smoke",
			() -> EntityType.Builder.<SmokeEntity>of(SmokeEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
					.clientTrackingRange(4).updateInterval(10).fireImmune().build("smoke"));

	public static final RegistryObject<EntityType<MFRArrowEntity>> ARROW = ENTITIES.register("arrow",
			() -> EntityType.Builder.<MFRArrowEntity>of(MFRArrowEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
					.clientTrackingRange(4).updateInterval(20).build("arrow"));

	public static final RegistryObject<EntityType<minefantasy.mfr.bomb.BombEntity>> BOMB = ENTITIES.register("bomb",
			() -> EntityType.Builder.<minefantasy.mfr.bomb.BombEntity>of(minefantasy.mfr.bomb.BombEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
					.clientTrackingRange(4).updateInterval(2).build("bomb"));
	public static final RegistryObject<EntityType<minefantasy.mfr.bomb.MineEntity>> MINE = ENTITIES.register("mine",
			() -> EntityType.Builder.<minefantasy.mfr.bomb.MineEntity>of(minefantasy.mfr.bomb.MineEntity::new, MobCategory.MISC).sized(0.5F, 0.25F)
					.clientTrackingRange(4).updateInterval(10).build("mine"));

	public static final RegistryObject<EntityType<minefantasy.mfr.gadget.ParachuteEntity>> PARACHUTE = ENTITIES.register("parachute",
			() -> EntityType.Builder.<minefantasy.mfr.gadget.ParachuteEntity>of(minefantasy.mfr.gadget.ParachuteEntity::new, MobCategory.MISC)
					.sized(2F, 4F).clientTrackingRange(10).updateInterval(1).build("parachute"));

	public static final RegistryObject<EntityType<minefantasy.mfr.cogwork.CogworkEntity>> COGWORK = ENTITIES.register("cogwork",
			() -> EntityType.Builder.<minefantasy.mfr.cogwork.CogworkEntity>of(minefantasy.mfr.cogwork.CogworkEntity::new, MobCategory.MISC)
					.sized(1.5F, 2.5F).clientTrackingRange(10).build("cogwork"));

	// ------------------------------------------------------------------ mobs (M8a)
	public static final RegistryObject<EntityType<minefantasy.mfr.mob.DragonEntity>> DRAGON = ENTITIES.register("dragon",
			() -> EntityType.Builder.<minefantasy.mfr.mob.DragonEntity>of(minefantasy.mfr.mob.DragonEntity::new, MobCategory.MONSTER)
					.sized(3F, 2F).fireImmune().clientTrackingRange(16).build("dragon"));
	public static final RegistryObject<EntityType<minefantasy.mfr.mob.DragonBreathEntity>> DRAGON_BREATH = ENTITIES.register("dragon_breath",
			() -> EntityType.Builder.<minefantasy.mfr.mob.DragonBreathEntity>of(minefantasy.mfr.mob.DragonBreathEntity::new, MobCategory.MISC)
					.sized(0.75F, 0.75F).clientTrackingRange(8).updateInterval(2).build("dragon_breath"));
	public static final RegistryObject<EntityType<minefantasy.mfr.mob.MinotaurEntity>> MINOTAUR = ENTITIES.register("minotaur",
			() -> EntityType.Builder.<minefantasy.mfr.mob.MinotaurEntity>of(minefantasy.mfr.mob.MinotaurEntity::new, MobCategory.MONSTER)
					.sized(1.5F, 2.5F).clientTrackingRange(10).build("minotaur"));
	public static final RegistryObject<EntityType<minefantasy.mfr.mob.HoundEntity>> HOUND = ENTITIES.register("hound",
			() -> EntityType.Builder.<minefantasy.mfr.mob.HoundEntity>of(minefantasy.mfr.mob.HoundEntity::new, MobCategory.CREATURE)
					.sized(0.6F, 0.85F).clientTrackingRange(10).build("hound"));

	private MFREntities() {}
}
