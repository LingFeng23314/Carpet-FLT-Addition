// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.check;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

import static com.flt.carpetaddition.check.ArchitectureCheck.require;

final class MixinRegistrations
{
	interface Resources
	{
		JsonObject read(String path) throws IOException;
	}

	final Set<String> server = new TreeSet<>();
	final Set<String> client = new TreeSet<>();
	final Set<String> serverEntrypoints = new HashSet<>();

	MixinRegistrations(JsonObject mod, Resources resources) throws IOException
	{
		for (var entry : mod.getAsJsonObject("entrypoints").entrySet())
		{
			if (entry.getKey().equals("client"))
				continue;
			for (var item : entry.getValue().getAsJsonArray())
				serverEntrypoints.add(value(item, "value").split("::", 2)[0].replace('.', '/'));
		}
		require(!serverEntrypoints.isEmpty(), "Missing server entrypoints");

		for (var declaration : array(mod, "mixins"))
		{
			String path = value(declaration, "config");
			String environment = declaration.isJsonObject() && declaration.getAsJsonObject().has("environment")
					? value(declaration, "environment") : "*";
			require(Set.of("*", "client", "server").contains(environment), "Invalid mixin environment in " + path);
			JsonObject config = resources.read(path);
			require(config != null, "Missing mixin config " + path);
			require(config.has("package") && !config.get("package").getAsString().isBlank(), "Missing mixin package in " + path);
			String prefix = config.get("package").getAsString().replace('.', '/') + "/";
			for (String section : new String[]{"mixins", "client", "server"})
			{
				for (var mixin : array(config, section))
				{
					String name = prefix + mixin.getAsString().replace('.', '/');
					boolean onServer = !environment.equals("client") && !section.equals("client");
					boolean onClient = !environment.equals("server") && !section.equals("server");
					require(onServer || onClient, "Unreachable mixin section in " + path + ": " + name);
					require(!onServer || server.add(name), "Duplicate server mixin " + name);
					require(!onClient || client.add(name), "Duplicate client mixin " + name);
				}
			}
		}
	}

	private static JsonArray array(JsonObject config, String key)
	{
		return config.has(key) ? config.getAsJsonArray(key) : new JsonArray();
	}

	private static String value(JsonElement item, String key)
	{
		return (item.isJsonObject() ? item.getAsJsonObject().get(key) : item).getAsString();
	}
}
