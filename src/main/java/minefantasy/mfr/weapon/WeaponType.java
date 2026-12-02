/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.weapon;

/**
 * The eleven melee weapon types and their 1.12.2 numbers (ItemWeaponMFR and its subclasses). Damage ratios are
 * cutting / blunt / piercing parts, used by armour (M5c).
 */
public enum WeaponType {
	SWORD(new Stats().speed(-2.4F).ratio(Stats.SLASHING).counter(Stats.PIERCING, 0.75F).parryTime(10).parryAngle(1F)
			.parryDamage(2F, 1.5F).parryWear(Wear.ONE).stamina(1F).mobsParry().weaponClass(WeaponClass.BLADE)),
	WARAXE(new Stats().damage(0.5F).speed(-2.6F).ratio(Stats.HACKING).penetration(-0.1F).counter(Stats.PIERCING, 1F).parryTime(15)
			.stamina(1.2F).woodParry(0.7F).disablesShields().charges().injury(200, 600).weaponClass(WeaponClass.AXE)),
	MACE(new Stats().damage(1F).speed(-2.8F).ratio(Stats.CRUSHING).noCounter().parryTime(15).parryWear(Wear.DOUBLE).knockback(1.5F)
			.stamina(1.5F).powerParry(40).woodParry(0.7F).durability(2F).weaponClass(WeaponClass.BLUNT)),
	DAGGER(new Stats().speed(-1.5F).ratio(Stats.PIERCING).counter(Stats.PIERCING, 1.5F).parryTime(5).parryDamage(0.5F, 0.5F)
			.parryWear(Wear.TWO).stamina(0.5F).decay(0.5F, 1.5F).melee(0.5F).ironParry(1.65F).weaponClass(WeaponClass.BLADE)),
	SPEAR(new Stats().speed(-2.5F).ratio(Stats.PIERCING).counter(Stats.CRUSHING, 0.75F).parryTime(20).parryAngle(0.85F, 1.2F)
			.knockback(2.5F).stamina(1.4F).heavy().reach(3F).balance(0.5F).mounted(4F).shieldOffhand().woodParry(0.7F).weaponClass(WeaponClass.POLEARM)),
	GREATSWORD(new Stats().speed(-2.8F).ratio(Stats.HEAVY_SLASHING).counter(Stats.CRUSHING, 0.5F).parryTime(20).parryAngle(1.5F)
			.parryDamage(3F, 1.5F).parryWear(Wear.ONE).parryFatigue(2F).stamina(2.5F).decay(1.25F, 1F).heavy().reach(2F).balance(0.5F).knockback(1.5F)
			.melee(1.5F).powerParry(50).mobsParry().twoHanded().ironParry(0.75F).durability(1.5F).weaponClass(WeaponClass.BLADE)),
	BATTLEAXE(new Stats().damage(0.5F).speed(-3F).ratio(Stats.HEAVY_HACKING).penetration(-0.1F).counter(Stats.CRUSHING, 0.5F)
			.parryTime(25).parryAngle(1F).parryFatigue(2F).stamina(3F).decay(1.25F, 1F).heavy().reach(2F).balance(0.75F).knockback(1.5F).melee(1.5F)
			.powerParry(50).twoHanded().woodParry(0.75F).disablesShields().charges().injury(300, 1000).durability(1.5F)
			.weaponClass(WeaponClass.AXE)),
	WARHAMMER(new Stats().damage(1F).speed(-3.2F).ratio(Stats.CRUSHING).counter(Stats.PIERCING, 0.75F).parryTime(25).parryAngle(1F)
			.parryWear(Wear.DOUBLE).parryFatigue(2F).stamina(3.75F).decay(1.25F, 1F).heavy().reach(2F).balance(0.75F).knockback(2F).melee(1.5F)
			.powerParry(80).twoHanded().woodParry(0.7F).durability(3F).weaponClass(WeaponClass.BLUNT)),
	KATANA(new Stats().speed(-2F).ratio(Stats.SLASHING).counter(Stats.PIERCING, 1.5F).parryTime(10).parryAngle(1F).parryDamage(1.5F, 1.5F)
			.parryWear(Wear.ONE).stamina(0.85F).decay(0.75F, 1.25F).heavy().reach(2F).knockback(-0.5F).melee(0.75F).powerParry(50).ironParry(0.75F)
			.durability(1.5F).weaponClass(WeaponClass.BLADE)),
	HALBEARD(new Stats().speed(-2.8F).ratio(Stats.HEAVY_HACKING).counter(Stats.PIERCING, 0.75F).parryTime(30).parryAngle(1F, 1.5F)
			.knockback(3.5F).stamina(3.5F).heavy().reach(3F).balance(0.8F).melee(1.5F).twoHanded().woodParry(0.7F).disablesShields()
			.durability(2F).weaponClass(WeaponClass.POLEARM)),
	LANCE(new Stats().speed(-3.5F).ratio(Stats.HEAVY_PIERCING).noCounter().noParry().parryTime(20).knockback(5F).stamina(5F).heavy()
			.reach(3F).fixedMelee(2F).shieldOffhand().woodParry(0.7F).durability(2F).weaponClass(WeaponClass.POLEARM));

	/** Durability lost on a parry: one, two, the damage parried, or double that */
	public enum Wear { ONE, TWO, DAMAGE, DOUBLE }

	/** Hit sound family (1.12.2 WeaponClass.getSoundCategory; blades sound "blunt" and the rest "blade", as in 1.12.2) */
	public enum WeaponClass {
		BLADE("blunt"), BLUNT("blade"), AXE("blade"), POLEARM("blade");

		private final String sound;

		WeaponClass(String sound)
		{
			this.sound = sound;
		}

		public String getSound()
		{
			return sound;
		}
	}

	public static final class Stats {
		public static final float[] SLASHING = {1F, 0F, 0F};
		public static final float[] CRUSHING = {0F, 1F, 0F};
		public static final float[] HACKING = {4F, 1F, 0F};
		public static final float[] HEAVY_HACKING = {3F, 1F, 0F};
		public static final float[] PIERCING = {0F, 0F, 1F};
		public static final float[] HEAVY_PIERCING = {0F, 1F, 9F};
		public static final float[] HEAVY_SLASHING = {9F, 1F, 0F};

		float damage;
		float speed;
		float[] ratio = SLASHING;
		float penetration;
		boolean canCounter = true;
		float[] counterRatio = PIERCING;
		float counterDamage = 0.75F;
		boolean canParry = true;
		int parryTime = 15;
		float parryAngle = 0.75F;
		float parryAngleSneaking = -1F;
		float parryDamagePlayer = 1F;
		float parryDamageMob = 1F;
		Wear parryWear = Wear.DAMAGE;
		float parryFatigue = 1F;
		float stamina = 1F;
		/** Held: how tiring everything is, and the regen bonus on easy and normal (1.12.2 getDecayModifier/getRegenModifier) */
		float decay = 1F;
		float regen = 1F;
		boolean heavy;
		boolean twoHanded;
		boolean shieldOffhand;
		float reach;
		float balance;
		float knockback;
		float melee = 1F;
		float fixedMelee = -1F;
		float mounted;
		int powerParry = 30;
		boolean mobsParry;
		boolean disablesShields;
		boolean charges;
		int injuryMin;
		int injuryRange;
		float durability = 1F;
		/** Parry sound: wood parry (positive pitch) or the iron door hit (negative, its pitch negated) */
		float parrySound;
		WeaponClass weaponClass = WeaponClass.BLADE;

		Stats damage(float value) { damage = value; return this; }
		Stats speed(float value) { speed = value; return this; }
		Stats ratio(float[] value) { ratio = value; return this; }
		Stats penetration(float value) { penetration = value; return this; }
		Stats counter(float[] value, float multiplier) { counterRatio = value; counterDamage = multiplier; return this; }
		Stats noCounter() { canCounter = false; return this; }
		Stats noParry() { canParry = false; return this; }
		Stats parryTime(int value) { parryTime = value; return this; }
		Stats parryAngle(float value) { parryAngle = value; return this; }
		Stats parryAngle(float value, float sneaking) { parryAngle = value; parryAngleSneaking = sneaking; return this; }
		Stats parryDamage(float player, float mob) { parryDamagePlayer = player; parryDamageMob = mob; return this; }
		Stats parryWear(Wear value) { parryWear = value; return this; }
		Stats parryFatigue(float value) { parryFatigue = value; return this; }
		Stats stamina(float value) { stamina = value; return this; }
		Stats decay(float value, float regenBonus) { decay = value; regen = regenBonus; return this; }
		Stats heavy() { heavy = true; return this; }
		Stats twoHanded() { twoHanded = true; return this; }
		Stats shieldOffhand() { shieldOffhand = true; return this; }
		Stats reach(float value) { reach = value; return this; }
		Stats balance(float value) { balance = value; return this; }
		Stats knockback(float value) { knockback = value; return this; }
		Stats melee(float value) { melee = value; return this; }
		Stats fixedMelee(float value) { fixedMelee = value; return this; }
		Stats mounted(float value) { mounted = value; return this; }
		Stats powerParry(int value) { powerParry = value; return this; }
		Stats mobsParry() { mobsParry = true; return this; }
		Stats disablesShields() { disablesShields = true; return this; }
		Stats charges() { charges = true; return this; }
		Stats injury(int min, int range) { injuryMin = min; injuryRange = range; return this; }
		Stats durability(float value) { durability = value; return this; }
		Stats woodParry(float pitch) { parrySound = pitch; return this; }
		Stats ironParry(float pitch) { parrySound = -pitch; return this; }
		Stats weaponClass(WeaponClass value) { weaponClass = value; return this; }
	}

	private final Stats stats;

	WeaponType(Stats stats)
	{
		this.stats = stats;
	}

	public Stats stats()
	{
		return stats;
	}
}
