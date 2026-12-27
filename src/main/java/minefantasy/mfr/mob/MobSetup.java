/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.mob;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.init.MFREntities;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Attributes and spawn rules of the mobs */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MobSetup {

	private MobSetup() {}

	@SubscribeEvent
	public static void attributes(EntityAttributeCreationEvent event)
	{
		event.put(MFREntities.DRAGON.get(), DragonEntity.createAttributes().build());
		event.put(MFREntities.MINOTAUR.get(), MinotaurEntity.createAttributes().build());
		event.put(MFREntities.HOUND.get(), Wolf.createAttributes().build());
	}

	@SubscribeEvent
	public static void spawnPlacements(SpawnPlacementRegisterEvent event)
	{
		event.register(MFREntities.MINOTAUR.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
		event.register(MFREntities.DRAGON.get(), SpawnPlacements.Type.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
		event.register(MFREntities.HOUND.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				net.minecraft.world.entity.animal.Animal::checkAnimalSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
	}
}
