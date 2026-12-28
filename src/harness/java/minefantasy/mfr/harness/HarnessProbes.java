/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - verification harness (development only, never released)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.harness;

import minefantasy.mfr.armour.ArmourDesign;
import minefantasy.mfr.armour.ArmourWeights;
import minefantasy.mfr.heating.SmithingData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Checks that run the same on the client and the server (no client classes here, so a dedicated server can load it) */
public final class HarnessProbes {

	private HarnessProbes() {}

	/**
	 * The harness datapack's overrides as this side sees them (R3-03, R5-01): "present" = leather horse armour heavy
	 * 9 kg (no competing file), turtle helmet heavy 9 kg (beats the built-in medium 12 from a different file id: higher
	 * datapack), coal forge fuel 777/888 (same-id replacement of the built-in 900/1500); "absent" = no horse entry,
	 * turtle medium 12, coal 900/1500; anything else is "mixed".
	 */
	public static String overrideState()
	{
		ArmourWeights.Entry horse = ArmourWeights.get(new ItemStack(Items.LEATHER_HORSE_ARMOR));
		ArmourWeights.Entry turtle = ArmourWeights.get(new ItemStack(Items.TURTLE_HELMET));
		SmithingData.ForgeFuel coal = SmithingData.getFuel(new ItemStack(Items.COAL));
		boolean horseOn = horse != null && horse.weightClass() == ArmourDesign.WeightClass.HEAVY && horse.weight() == 9F;
		boolean turtleOn = turtle != null && turtle.weightClass() == ArmourDesign.WeightClass.HEAVY && turtle.weight() == 9F;
		boolean turtleBuiltIn = turtle != null && turtle.weightClass() == ArmourDesign.WeightClass.MEDIUM && turtle.weight() == 12F;
		boolean coalOn = coal != null && coal.duration() == 777F && coal.temperature() == 888;
		boolean coalBuiltIn = coal != null && coal.duration() == 900F && coal.temperature() == 1500;
		if (horseOn && turtleOn && coalOn)
			return "present";
		if (horse == null && turtleBuiltIn && coalBuiltIn)
			return "absent";
		return "mixed (horse " + horse + ", turtle " + turtle + ", coal " + (coal == null ? null : coal.duration() + "/" + coal.temperature()) + ")";
	}
}
