/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.advancement;

import com.google.gson.JsonObject;
import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

import javax.annotation.Nullable;

/**
 * Advancement criterion {@code minefantasyreforged:research}: the player finished a research entry. Optional
 * {@code "research": "<entry name>"}; without it any entry counts.
 */
public class ResearchTrigger extends SimpleCriterionTrigger<ResearchTrigger.Instance> {

	static final ResourceLocation ID = MineFantasyReforged.id("research");

	@Override
	public ResourceLocation getId()
	{
		return ID;
	}

	@Override
	protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context)
	{
		return new Instance(player, json.has("research") ? GsonHelper.getAsString(json, "research") : null);
	}

	public void fire(ServerPlayer player, String research)
	{
		trigger(player, instance -> instance.research == null || instance.research.equals(research));
	}

	public static class Instance extends AbstractCriterionTriggerInstance {

		@Nullable
		private final String research;

		public Instance(ContextAwarePredicate player, @Nullable String research)
		{
			super(ID, player);
			this.research = research;
		}

		@Override
		public JsonObject serializeToJson(SerializationContext context)
		{
			JsonObject json = super.serializeToJson(context);
			if (research != null)
				json.addProperty("research", research);
			return json;
		}
	}
}
