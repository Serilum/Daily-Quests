package com.serilum.dailyquests.neoforge.events;

import com.serilum.dailyquests.events.DailyQuestsClientEvents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public class NeoForgeDailyQuestClientEvents {
	@SubscribeEvent
	public static void onClientTick(ClientTickEvent.Post e) {
		DailyQuestsClientEvents.onClientTick();
	}
}