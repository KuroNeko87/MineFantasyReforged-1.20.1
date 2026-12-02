/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.archery;

/**
 * Arrow head designs (1.12.2 ArrowType): how heavy they fly, how hard they hit, and what kind of wound they make
 * (cutting, blunt, piercing). The 1.12.2 velocity modifier was applied before the arrow was shot and so never did
 * anything; it is kept for reference only.
 */
public enum ArrowType {
	NORMAL("normal", 1F, 1F, 1F, new float[] {1F, 0F, 3F}, 0F, false),
	BODKIN("bodkin", 1.5F, 0.65F, 0.75F, new float[] {0F, 0F, 1F}, 0F, false),
	BROADHEAD("broad", 0.8F, 1.2F, 1.5F, new float[] {1F, 0F, 2F}, -0.5F, false),
	BOLT("bolt", 1.5F, 1.5F, 1.5F, new float[] {0F, 0F, 1F}, 0F, true),
	/** Bomb arrows and bolts (M7b): a blunt knock, the blast does the rest */
	EXPLOSIVE("explosive", 1F, 2F, 0.25F, new float[] {0F, 1F, 0F}, 0F, false),
	EXPLOSIVE_BOLT("explosivebolt", 1.5F, 2F, 0.25F, new float[] {0F, 1F, 0F}, 0F, true);

	private final String name;
	private final float velocity;
	private final float weight;
	private final float damage;
	private final float[] ratio;
	private final float penetration;
	private final boolean bolt;

	ArrowType(String name, float velocity, float weight, float damage, float[] ratio, float penetration, boolean bolt)
	{
		this.name = name;
		this.velocity = velocity;
		this.weight = weight;
		this.damage = damage;
		this.ratio = ratio;
		this.penetration = penetration;
		this.bolt = bolt;
	}

	public String getName()
	{
		return name;
	}

	public float getVelocity()
	{
		return velocity;
	}

	/** Gravity factor before the head's density */
	public float getWeight()
	{
		return weight;
	}

	public float getDamage()
	{
		return damage;
	}

	/** Cutting, blunt, piercing */
	public float[] getRatio()
	{
		return ratio;
	}

	/** Added to the armour factor, as for weapons: 1.12.2 gave broadheads -0.5, so armour stops half as much of them */
	public float getPenetration()
	{
		return penetration;
	}

	/** Bolts go in crossbows, the rest in bows */
	public boolean isBolt()
	{
		return bolt;
	}
}
