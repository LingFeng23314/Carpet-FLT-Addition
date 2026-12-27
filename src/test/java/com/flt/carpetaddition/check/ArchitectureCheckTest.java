// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.check;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.classfile.Annotation;
import java.lang.classfile.AnnotationElement;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.attribute.RuntimeInvisibleAnnotationsAttribute;
import java.lang.constant.ClassDesc;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

// 用内存中的 class 文件验证检查器，错误样例不能进入成品或游戏类路径。
final class ArchitectureCheckTest
{
	private static final String ROOT = "com/flt/carpetaddition/";
	private static final String ENTRY = ROOT + "entrypoint/Main";
	private static final String MIXIN = ROOT + "mixin/Example";
	private static final String CLIENT = "net/minecraft/client/Minecraft";
	private static final String SHARED = "\"mixins\":[\"Example\"]";

	@Test
	void mixinsMustBeRegisteredOnTheCorrectSide() throws IOException
	{
		var classes = new HashMap<String, ClassModel>();
		classes.put(ENTRY, model(ENTRY, null, null));
		classes.put(MIXIN, model(MIXIN, null, "net/minecraft/world/entity/Entity"));
		var both = registrations(SHARED);
		ArchitectureCheck.verify(classes, both);
		assertEquals(Set.of(MIXIN), both.client);
		assertEquals(both.client, both.server);

		classes.put(MIXIN, model(MIXIN, null, CLIENT));
		var client = registrations("\"client\":[\"Example\"]");
		ArchitectureCheck.verify(classes, client);
		assertTrue(client.server.isEmpty());
		assertTrue(client.client.contains(MIXIN));
		reject(classes, both, "Server references client");
		reject(classes, registrations("\"server\":[]"), "Mixin annotation/registration mismatch");
		classes.put(MIXIN, model(MIXIN, null, null));
		reject(classes, both, "Mixin annotation/registration mismatch");
		classes.remove(MIXIN);
		reject(classes, both, "Missing mixin class");
	}

	@Test
	void missingOrDuplicateMixinRegistrationsAreRejected()
	{
		var missing = assertThrows(IllegalStateException.class, () -> registrations(null));
		assertTrue(missing.getMessage().startsWith("Missing mixin config"));
		var duplicate = assertThrows(IllegalStateException.class, () -> registrations(SHARED + ",\"server\":[\"Example\"]"));
		assertTrue(duplicate.getMessage().startsWith("Duplicate server mixin"));
	}

	@Test
	void serverCannotReachClientOrLoadCompatFromCore() throws IOException
	{
		var classes = new HashMap<String, ClassModel>();
		var empty = registrations("\"mixins\":[]");
		String core = ROOT + "core/Api";
		classes.put(ENTRY, model(ENTRY, core, null));
		classes.put(core, model(core, CLIENT, null));
		reject(classes, empty, "Server references client");
		classes.put(core, model(core, ROOT + "compat/Optional", null));
		reject(classes, empty, "Forbidden core dependency");
	}

	@Test
	void acyclicFeatureDependenciesAreAllowed() throws IOException
	{
		var classes = new HashMap<String, ClassModel>();
		var empty = registrations("\"mixins\":[]");
		String storage = ROOT + "feature/storage/Index";
		String logistics = ROOT + "feature/logistics/Order";
		classes.put(ENTRY, model(ENTRY, logistics, null));
		classes.put(storage, model(storage, null, null));
		classes.put(logistics, model(logistics, storage, null));
		ArchitectureCheck.verify(classes, empty);
		classes.put(storage, model(storage, logistics, null));
		reject(classes, empty, "Module cycle");
	}

	private static ClassModel model(String name, String fieldType, String target)
	{
		var cf = ClassFile.of();
		return cf.parse(cf.build(ClassDesc.ofInternalName(name), builder -> {
			if (fieldType != null)
				builder.withField("dependency", ClassDesc.ofInternalName(fieldType), 0);
			if (target != null)
			{
				var mixin = Annotation.of(ClassDesc.of("org.spongepowered.asm.mixin.Mixin"),
						AnnotationElement.ofArray("value", AnnotationValue.ofClass(ClassDesc.ofInternalName(target))));
				builder.with(RuntimeInvisibleAnnotationsAttribute.of(mixin));
			}
		}));
	}

	private static MixinRegistrations registrations(String sections) throws IOException
	{
		var metadata = JsonParser.parseString("""
				{"entrypoints":{"main":["com.flt.carpetaddition.entrypoint.Main"]},"mixins":["example.json"]}
				""").getAsJsonObject();
		return new MixinRegistrations(metadata, path -> sections == null ? null :
				JsonParser.parseString("{\"package\":\"com.flt.carpetaddition.mixin\"," + sections + "}").getAsJsonObject());
	}

	private static void reject(Map<String, ClassModel> classes, MixinRegistrations mixins, String expected)
	{
		var failure = assertThrows(IllegalStateException.class, () -> ArchitectureCheck.verify(classes, mixins));
		assertTrue(failure.getMessage().startsWith(expected), failure::getMessage);
	}
}
