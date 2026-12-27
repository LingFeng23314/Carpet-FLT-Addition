// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.entrypoint;

import carpet.CarpetExtension;
import carpet.CarpetServer;
import carpet.api.settings.SettingsManager;
import carpet.utils.Translations;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import java.util.Map;

public final class FltInitializer implements ModInitializer, CarpetExtension
{
	private static final String MOD_ID = "carpet-flt-addition";
	private static final String LANG_PATH = "assets/" + MOD_ID + "/lang/";

	// Carpet 解析自身规则时就会请求扩展翻译，早于扩展的 onGameStarted。
	private static final Map<String, String> ENGLISH = Translations.getTranslationFromResourcePath(LANG_PATH + "en_us.json");
	private static final Map<String, String> CHINESE = Translations.getTranslationFromResourcePath(LANG_PATH + "zh_cn.json");

	private SettingsManager settings;

	@Override
	public void onInitialize()
	{
		CarpetServer.manageExtension(this);
	}

	@Override
	public void onGameStarted()
	{
		var metadata = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow().getMetadata();
		this.settings = new SettingsManager(metadata.getVersion().getFriendlyString(), "flt", metadata.getName());
	}

	@Override
	public SettingsManager extensionSettingsManager()
	{
		// Carpet 负责注册命令、按存档读取 flt.conf，并在关服时复位规则。
		return this.settings;
	}

	@Override
	public Map<String, String> canHasTranslations(String lang)
	{
		return "zh_cn".equalsIgnoreCase(lang) ? CHINESE : ENGLISH;
	}
}
