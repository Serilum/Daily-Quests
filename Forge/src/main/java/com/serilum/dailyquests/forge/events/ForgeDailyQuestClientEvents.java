package com.serilum.dailyquests.forge.events;

import com.serilum.dailyquests.events.DailyQuestsClientEvents;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;

import java.lang.invoke.MethodHandles;

public class ForgeDailyQuestClientEvents {
	public static void registerEventsInBus() {
		// BusGroup.DEFAULT.register(MethodHandles.lookup(), ForgeDailyQuestClientEvents.class);

		TickEvent.ClientTickEvent.Post.BUS.addListener(ForgeDailyQuestClientEvents::onClientTick);
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent.Post e) {
		DailyQuestsClientEvents.onClientTick();
	}
}