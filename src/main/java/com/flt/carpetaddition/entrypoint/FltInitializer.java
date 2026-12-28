// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.entrypoint;

import carpet.CarpetExtension;
import carpet.CarpetServer;
import carpet.api.settings.CarpetRule;
import carpet.api.settings.SettingsManager;
import carpet.utils.Translations;
import com.flt.carpetaddition.core.profiling.TickProfiler;
import com.flt.carpetaddition.core.profiling.TickProfiler.Module;
import com.flt.carpetaddition.integration.carpet.FltSettings;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import org.slf4j.LoggerFactory;

import java.util.Map;

public final class FltInitializer implements ModInitializer, CarpetExtension
{
	private static final String MOD_ID = "carpet-flt-addition";
	private static final String LANG_PATH = "assets/" + MOD_ID + "/lang/";

	// Carpet 解析自身规则时就会请求扩展翻译，早于扩展的 onGameStarted。
	private static final Map<String, String> ENGLISH = Translations.getTranslationFromResourcePath(LANG_PATH + "en_us.json");
	private static final Map<String, String> CHINESE = Translations.getTranslationFromResourcePath(LANG_PATH + "zh_cn.json");

	private SettingsManager settings;
	private TickProfiler profiler;

	@Override
	public void onInitialize()
	{
		CarpetServer.manageExtension(this);
	}

	@Override
	public void onGameStarted()
	{
		var metadata = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow().getMetadata();
		this.settings = new SettingsManager(metadata.getVersion().getFriendlyString(), "flt", metadata.getName())
		{
			@Override
			public void notifyRuleChanged(CommandSourceStack source, CarpetRule<?> rule, String input)
			{
				// 统计一次变更的整批观察者通知和客户端同步，保留 Carpet 自身的处理顺序。
				TickProfiler active = profiler;
				if (active == null || !active.enabled(Module.CARPET) || source == null || !source.getServer().isSameThread())
				{
					super.notifyRuleChanged(source, rule, input);
					return;
				}
				active.begin(Module.CARPET);
				try
				{
					super.notifyRuleChanged(source, rule, input);
				}
				finally
				{
					active.end(Module.CARPET, 1);
				}
			}
		};
		this.settings.parseSettingsClass(FltSettings.class);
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

	@Override
	public void onServerLoaded(MinecraftServer server)
	{
		String modules = System.getProperty("flt.profile");
		try
		{
			this.profiler = TickProfiler.create(modules);
		}
		catch (IllegalArgumentException e)
		{
			this.profiler = null;
			LoggerFactory.getLogger(MOD_ID).warn("Invalid flt.profile value '{}', profiling disabled", modules, e);
		}
	}

	@Override
	public void onTick(MinecraftServer server)
	{
		if (this.profiler != null)
			this.profiler.finishTick();
	}

	@Override
	public void onServerClosed(MinecraftServer server)
	{
		TickProfiler active = this.profiler;
		this.profiler = null;
		if (active == null)
			return;

		var logger = LoggerFactory.getLogger(MOD_ID);
		for (Module module : Module.values())
		{
			if (!active.enabled(module))
				continue;
			logger.info("FLT profiler {} main {}", module, active.summary(module, false));
			logger.info("FLT profiler {} async {}", module, active.summary(module, true));
		}
	}
}
