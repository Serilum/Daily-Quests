package com.serilum.dailyquests;

import com.mojang.blaze3d.platform.InputConstants;
import com.natamus.collective.services.Services;
import com.serilum.dailyquests.config.ConfigHandler;
import com.serilum.dailyquests.data.ConstantsClient;
import com.serilum.dailyquests.networking.PacketRegistration;

public class ModCommon {

	public static void init() {
		registerPackets();

		ConfigHandler.initConfig();
		load();
	}

	private static void load() {

	}

	public static void registerPackets() {
		new PacketRegistration().init();
	}

	public static void registerHotkeys() {
		if (!Services.MODLOADER.isClientSide()) {
			return;
		}

		ConstantsClient.toggleQuestListKey = Services.REGISTERKEYMAPPING.registerKeyMapping("collective.dailyquests.key.togglequestlistcollapse", InputConstants.KEY_PERIOD,"key.categories.misc");
	}
}