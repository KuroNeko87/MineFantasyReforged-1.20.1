/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.client;

import com.mojang.blaze3d.platform.InputConstants;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.network.MFRNetwork;
import minefantasy.mfr.network.RemoveOffhandPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** MineFantasy keys (1.12.2 MineFantasyKeybindings). The reload menu key went with the crossbow ammo screen. */
public final class MFRKeyBindings {

	public static final KeyMapping REMOVE_OFFHAND = new KeyMapping("key.mfr.remove_offhand", KeyConflictContext.IN_GAME,
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.category.mfr.general");

	private MFRKeyBindings() {}

	@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
	public static final class Register {

		@SubscribeEvent
		public static void onRegister(RegisterKeyMappingsEvent event)
		{
			event.register(REMOVE_OFFHAND);
		}
	}

	@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT)
	public static final class Ticks {

		@SubscribeEvent
		public static void onClientTick(TickEvent.ClientTickEvent event)
		{
			if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null)
				return;
			while (REMOVE_OFFHAND.consumeClick())
				MFRNetwork.sendToServer(new RemoveOffhandPacket());
		}
	}
}
