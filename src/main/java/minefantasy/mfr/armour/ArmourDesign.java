/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.armour;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * How a kind of armour is built (1.12.2 ArmourDesign): its protection and durability factors, the weight of a whole
 * suit in kg (times the material's density for metal armour), its bulk, how well it stands up to cutting, blunt and
 * piercing blows, and whether it counts as light, medium or heavy.
 */
public final class ArmourDesign {

	public enum WeightClass {
		LIGHT, MEDIUM, HEAVY;

		/** What this adds to the wearer's bulk, per piece (1.12.2 getEquipmentBulk) */
		public float bulk()
		{
			return ordinal();
		}

		public String getName()
		{
			return name().toLowerCase(Locale.ROOT);
		}

		public static WeightClass byName(String name)
		{
			return valueOf(name.toUpperCase(Locale.ROOT));
		}
	}

	private static final Map<String, ArmourDesign> DESIGNS = new HashMap<>();

	//                                                                     prot  dura  weight bulk   cutting blunt pierce
	public static final ArmourDesign CLOTH = new ArmourDesign("clothing", 1.0F, 1.0F, 0F, 0.25F, 0.5F, 1.0F, 0.5F, WeightClass.LIGHT);
	public static final ArmourDesign SOLID = new ArmourDesign("solid", 1.0F, 1.0F, 60F, 1.00F, 1.0F, 1.0F, 1.0F, WeightClass.MEDIUM);
	public static final ArmourDesign MAIL = new ArmourDesign("mail", 1.0F, 1.0F, 35F, 0.75F, 1.0F, 0.7F, 0.9F, WeightClass.MEDIUM);
	public static final ArmourDesign PLATE = new ArmourDesign("plate", 1.5F, 1.0F, 40F, 1.00F, 1.0F, 1.0F, 0.6F, WeightClass.HEAVY);
	public static final ArmourDesign LEATHER = new ArmourDesign("leather", 1.0F, 1.0F, 10F, 0.25F, 0.7F, 1.0F, 0.5F, WeightClass.LIGHT);
	public static final ArmourDesign PADDING = new ArmourDesign("padding", 1.0F, 1.0F, 10F, 1.00F, 0.85F, 0.9F, 0.6F, WeightClass.LIGHT);
	public static final ArmourDesign STUDDED = new ArmourDesign("studded", 0.8F, 1.0F, 10F, 0.25F, 0.6F, 1.2F, 0.9F, WeightClass.LIGHT);
	public static final ArmourDesign SCALEMAIL = new ArmourDesign("scalemail", 1.0F, 1.0F, 8F, 0.30F, 1.0F, 1.0F, 1.0F, WeightClass.MEDIUM);
	public static final ArmourDesign CHAINMAIL = new ArmourDesign("chainmail", 1.0F, 1.0F, 8F, 0.65F, 1.2F, 0.6F, 1.2F, WeightClass.MEDIUM);
	public static final ArmourDesign SPLINTMAIL = new ArmourDesign("splintmail", 1.2F, 1.0F, 12F, 0.75F, 1.0F, 1.0F, 1.0F, WeightClass.HEAVY);
	public static final ArmourDesign FIELDPLATE = new ArmourDesign("fieldplate", 1.2F, 1.0F, 16F, 1.00F, 1.25F, 1.25F, 1.0F, WeightClass.HEAVY);

	private final String name;
	private final float protection;
	private final float durability;
	private final float weight;
	private final float bulk;
	private final float[] traits;
	private final WeightClass weightClass;

	private ArmourDesign(String name, float protection, float durability, float weight, float bulk, float cutting, float blunt, float piercing,
			WeightClass weightClass)
	{
		this.name = name;
		this.protection = protection;
		this.durability = durability;
		this.weight = weight;
		this.bulk = bulk;
		this.traits = new float[] {cutting, blunt, piercing};
		this.weightClass = weightClass;
		DESIGNS.put(name, this);
	}

	public static ArmourDesign byName(String name)
	{
		return DESIGNS.get(name.toLowerCase(Locale.ROOT));
	}

	public String getName()
	{
		return name;
	}

	/** Protection against basic damage, 1 being normal for the material */
	public float getProtection()
	{
		return protection;
	}

	public float getDurability()
	{
		return durability;
	}

	/** kg for a whole suit */
	public float getWeight()
	{
		return weight;
	}

	public float getBulk()
	{
		return bulk;
	}

	/** 0 cutting, 1 blunt, 2 piercing */
	public float getTrait(int type)
	{
		return traits[type];
	}

	public WeightClass getWeightClass()
	{
		return weightClass;
	}
}
