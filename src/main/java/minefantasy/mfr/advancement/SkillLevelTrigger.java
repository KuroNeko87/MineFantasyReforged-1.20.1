/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.advancement;

import com.google.gson.JsonObject;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.knowledge.Skill;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Advancement criterion {@code minefantasyreforged:skill_level}: a skill reached a level. {@code "level": n} (the
 * minimum) and optional {@code "skill": "artisanry"}; without a skill any skill counts.
 */
public class SkillLevelTrigger extends SimpleCriterionTrigger<SkillLevelTrigger.Instance> {

	static final ResourceLocation ID = MineFantasyReforged.id("skill_level");

	@Override
	public ResourceLocation getId()
	{
		return ID;
	}

	@Override
	protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context)
	{
		Skill skill = null;
		if (json.has("skill"))
		{
			String name = GsonHelper.getAsString(json, "skill").toLowerCase(Locale.ROOT);
			for (Skill s : Skill.values())
				if (s.name().toLowerCase(Locale.ROOT).equals(name))
					skill = s;
		}
		return new Instance(player, skill, GsonHelper.getAsInt(json, "level", 1));
	}

	public void fire(ServerPlayer player, Skill skill, int level)
	{
		trigger(player, instance -> (instance.skill == null || instance.skill == skill) && level >= instance.level);
	}

	public static class Instance extends AbstractCriterionTriggerInstance {

		@Nullable
		private final Skill skill;
		private final int level;

		public Instance(ContextAwarePredicate player, @Nullable Skill skill, int level)
		{
			super(ID, player);
			this.skill = skill;
			this.level = level;
		}

		@Override
		public JsonObject serializeToJson(SerializationContext context)
		{
			JsonObject json = super.serializeToJson(context);
			if (skill != null)
				json.addProperty("skill", skill.name().toLowerCase(Locale.ROOT));
			json.addProperty("level", level);
			return json;
		}
	}
}
