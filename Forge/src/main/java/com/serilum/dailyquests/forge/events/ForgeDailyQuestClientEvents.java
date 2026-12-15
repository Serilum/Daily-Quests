package com.serilum.dailyquests.forge.events;

import com.serilum.dailyquests.events.DailyQuestsClientEvents;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ForgeDailyQuestClientEvents {
	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent e) {
		if (!e.phase.equals(TickEvent.Phase.START)) {
			return;
		}

		DailyQuestsClientEvents.onClientTick();
	}
}