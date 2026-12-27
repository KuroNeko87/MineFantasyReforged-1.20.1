/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.init;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Sound events (1.12.2 MineFantasySounds). sounds.json holds every 1.12.2 sound (names lower cased, updateResearch ->
 * update_research); they get registered here as the code that plays them is ported.
 */
public final class MFRSounds {

	public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MineFantasyReforged.MOD_ID);

	public static final RegistryObject<SoundEvent> UPDATE_RESEARCH = register("update_research");
	public static final RegistryObject<SoundEvent> FLIP_PAGE = register("block.flip_page");
	public static final RegistryObject<SoundEvent> MYTHIC_ORE = register("block.mythicore");

	public static final RegistryObject<SoundEvent> ANVIL_SUCCEED = register("block.anvilsucceed");
	public static final RegistryObject<SoundEvent> ANVIL_FAIL = register("block.anvilfail");
	public static final RegistryObject<SoundEvent> BELLOWS = register("block.bellows");
	// Carpenter recipe sounds, looked up by name from the recipes
	public static final RegistryObject<SoundEvent> HAMMER_CARPENTER = register("block.hammercarpenter");
	public static final RegistryObject<SoundEvent> SAW_CARPENTER = register("block.sawcarpenter");
	public static final RegistryObject<SoundEvent> MALLET_CARPENTER = register("block.carpentermallet");
	public static final RegistryObject<SoundEvent> CRAFT_PRIMITIVE = register("block.craftprimitive");
	public static final RegistryObject<SoundEvent> TWIST_BOLT = register("block.twistbolt");
	public static final RegistryObject<SoundEvent> QUERN = register("block.quern");
	public static final RegistryObject<SoundEvent> FURNACE_OPEN = register("block.furnace_open");
	public static final RegistryObject<SoundEvent> FURNACE_CLOSE = register("block.furnace_close");
	public static final RegistryObject<SoundEvent> CRITICAL = register("weapon.critical");
	public static final RegistryObject<SoundEvent> BOW_FIRE = register("weapon.bow_fire");
	public static final RegistryObject<SoundEvent> COGWORK_IDLE = register("entity.cogwork.idle");
	public static final RegistryObject<SoundEvent> COGWORK_TOOT = register("entity.cogwork.toot");
	public static final RegistryObject<SoundEvent> ARROW_HIT = register("weapon.arrow_hit");
	public static final RegistryObject<SoundEvent> CROSSBOW_LOAD = register("weapon.crossbowload");
	public static final RegistryObject<SoundEvent> CROSSBOW_FIRE = register("weapon.crossbow_fire");
	public static final RegistryObject<SoundEvent> WOOD_PARRY = register("weapon.wood_parry");
	public static final RegistryObject<SoundEvent> DRAGON_BITE = register("mob.dragon.bite");
	public static final RegistryObject<SoundEvent> DRAGON_FIRE = register("mob.dragon.fire");
	public static final RegistryObject<SoundEvent> DRAGON_HURT = register("mob.dragon.hurt");
	public static final RegistryObject<SoundEvent> DRAGON_SAY = register("mob.dragon.say");
	public static final RegistryObject<SoundEvent> DRAGON_STEP = register("mob.dragon.step");
	public static final RegistryObject<SoundEvent> MINOTAUR_DEATH = register("mob.minotaur.death");
	public static final RegistryObject<SoundEvent> MINOTAUR_HURT = register("mob.minotaur.hurt");
	public static final RegistryObject<SoundEvent> MINOTAUR_SAY = register("mob.minotaur.say");
	public static final RegistryObject<SoundEvent> HIT_BLUNT_WOOD = register("weapon.hit.blunt.wood");
	public static final RegistryObject<SoundEvent> HIT_BLUNT_STONE = register("weapon.hit.blunt.stone");
	public static final RegistryObject<SoundEvent> HIT_BLUNT_METAL = register("weapon.hit.blunt.metal");
	public static final RegistryObject<SoundEvent> HIT_BLADE_WOOD = register("weapon.hit.blade.wood");
	public static final RegistryObject<SoundEvent> HIT_BLADE_STONE = register("weapon.hit.blade.stone");
	public static final RegistryObject<SoundEvent> HIT_BLADE_METAL = register("weapon.hit.blade.metal");

	private MFRSounds() {}

	private static RegistryObject<SoundEvent> register(String name)
	{
		return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(MineFantasyReforged.id(name)));
	}
}
