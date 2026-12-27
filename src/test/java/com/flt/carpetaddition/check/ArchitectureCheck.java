// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.check;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.lang.classfile.Annotation;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.AttributedElement;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.attribute.RuntimeInvisibleAnnotationsAttribute;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.classfile.constantpool.MethodTypeEntry;
import java.lang.classfile.constantpool.NameAndTypeEntry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class ArchitectureCheck
{
	private static final String ROOT = "com/flt/carpetaddition/";
	private static final Pattern TYPE = Pattern.compile("L([^;<]+)(?=[;<])");

	public static void main(String[] args) throws IOException
	{
		Map<String, ClassModel> classes = new HashMap<>();
		try (var files = Files.walk(Path.of(args[0])))
		{
			for (Path path : files.filter(p -> p.toString().endsWith(".class")).toList())
			{
				var model = ClassFile.of().parse(path);
				classes.put(model.thisClass().asInternalName(), model);
			}
		}
		Path resources = Path.of(args[1]).toAbsolutePath().normalize();
		JsonObject mod = JsonParser.parseString(Files.readString(resources.resolve("fabric.mod.json"))).getAsJsonObject();
		var mixins = new MixinRegistrations(mod, path -> {
			Path config = resources.resolve(path).normalize();
			require(config.startsWith(resources), "Invalid mixin config path " + path);
			return Files.isRegularFile(config) ? JsonParser.parseString(Files.readString(config)).getAsJsonObject() : null;
		});
		verify(classes, mixins);
		System.out.println("Architecture OK: " + classes.size() + " classes");
		System.out.println("Static mixins SERVER: " + mixins.server);
		System.out.println("Static mixins CLIENT: " + mixins.client);
	}

	static void verify(Map<String, ClassModel> classes, MixinRegistrations mixins)
	{
		Map<String, Set<String>> dependencies = new HashMap<>();
		Map<String, Set<String>> modules = new HashMap<>();
		var clientOnly = new HashSet<>(mixins.client);
		clientOnly.removeAll(mixins.server);
		for (var entry : classes.entrySet())
		{
			String name = entry.getKey();
			var model = entry.getValue();
			var references = readTypes(model);
			boolean annotated = false;
			for (var annotation : model.findAttribute(Attributes.runtimeInvisibleAnnotations())
					.map(RuntimeInvisibleAnnotationsAttribute::annotations).orElse(List.of()))
			{
				if (annotation.className().equalsString("Lorg/spongepowered/asm/mixin/Mixin;"))
				{
					annotated = true;
					addTargets(annotation, references);
				}
				if (annotation.className().equalsString("Lnet/fabricmc/api/Environment;")
						&& annotation.elements().getFirst().value() instanceof AnnotationValue.OfEnum env
						&& env.constantName().equalsString("CLIENT"))
					clientOnly.add(name);
			}
			boolean registered = mixins.server.contains(name) || mixins.client.contains(name);
			require(annotated == registered, "Mixin annotation/registration mismatch: " + name);
			dependencies.put(name, references);
			if (name.startsWith(ROOT))
				addEdges(name, references, modules);
		}

		var done = new HashSet<String>();
		for (String module : modules.keySet())
			visit(module, modules, new LinkedHashSet<>(), done);

		for (String type : mixins.client)
			require(classes.containsKey(type), "Missing mixin class " + type);
		for (String type : mixins.server)
			require(classes.containsKey(type), "Missing mixin class " + type);
		checkServer(mixins, dependencies, clientOnly);
	}

	private static void addEdges(String name, Set<String> references, Map<String, Set<String>> modules)
	{
		String from = module(name);
		for (String target : references)
		{
			if (!target.startsWith(ROOT))
				continue;
			String to = module(target);
			if (from.equals(to))
				continue;
			require(!from.equals("core") || !(to.equals("compat") || to.startsWith("feature/")),
					"Forbidden core dependency: " + name + " -> " + target);
			modules.computeIfAbsent(from, key -> new HashSet<>()).add(to);
		}
	}

	private static String module(String name)
	{
		String local = name.substring(ROOT.length());
		int end = local.indexOf('/', local.startsWith("feature/") ? "feature/".length() : 0);
		return end < 0 ? "" : local.substring(0, end);
	}

	private static void visit(String name, Map<String, Set<String>> modules, Set<String> path, Set<String> done)
	{
		if (done.contains(name))
			return;
		require(path.add(name), "Module cycle: " + path + " -> " + name);
		for (String to : modules.getOrDefault(name, Set.of()))
			visit(to, modules, path, done);
		path.remove(name);
		done.add(name);
	}

	private static void checkServer(MixinRegistrations mixins, Map<String, Set<String>> dependencies, Set<String> clientOnly)
	{
		// 从实际服务端入口检查传递引用，允许纯客户端入口独立引用渲染类。
		var queue = new ArrayDeque<>(mixins.server);
		queue.addAll(mixins.serverEntrypoints);
		Set<String> visited = new HashSet<>();
		while (!queue.isEmpty())
		{
			String name = queue.removeFirst();
			if (!visited.add(name))
				continue;
			require(dependencies.containsKey(name), "Missing server entrypoint " + name);
			require(!clientOnly.contains(name), "Server references client class: " + name);
			for (String type : dependencies.get(name))
			{
				require(!(type.startsWith("net/minecraft/client/") || type.startsWith("com/mojang/blaze3d/")
						|| type.startsWith("net/fabricmc/fabric/api/client/") || type.equals("net/fabricmc/api/ClientModInitializer")
						|| clientOnly.contains(type)),
						"Server references client class: " + name + " -> " + type);
				if (dependencies.containsKey(type))
					queue.addLast(type);
			}
		}
	}

	private static Set<String> readTypes(ClassModel model)
	{
		Set<String> types = new HashSet<>();
		// 仅取类型常量、声明与签名。字符串常量中出现类名不等于加载了该类。
		for (var entry : model.constantPool())
		{
			switch (entry)
			{
				case ClassEntry c -> descriptor(c.asSymbol().descriptorString(), types);
				case NameAndTypeEntry nt -> descriptor(nt.type().stringValue(), types);
				case MethodTypeEntry mt -> descriptor(mt.descriptor().stringValue(), types);
				default -> {}
			}
		}
		model.fields().forEach(field -> {
			descriptor(field.fieldType().stringValue(), types);
			signature(field, types);
		});
		model.methods().forEach(method -> {
			descriptor(method.methodType().stringValue(), types);
			signature(method, types);
		});
		signature(model, types);
		return types;
	}

	private static void addTargets(Annotation annotation, Set<String> types)
	{
		for (var pair : annotation.elements())
		{
			if (!(pair.value() instanceof AnnotationValue.OfArray targets))
				continue;
			for (var target : targets.values())
			{
				if (target instanceof AnnotationValue.OfClass c)
					descriptor(c.className().stringValue(), types);
				if (target instanceof AnnotationValue.OfString s)
					types.add(s.stringValue().replace('.', '/'));
			}
		}
	}

	private static void signature(AttributedElement element, Set<String> types)
	{
		element.findAttribute(Attributes.signature()).ifPresent(s -> descriptor(s.signature().stringValue(), types));
	}

	private static void descriptor(String value, Set<String> types)
	{
		var matcher = TYPE.matcher(value);
		while (matcher.find())
			types.add(matcher.group(1));
	}

	static void require(boolean condition, String failure)
	{
		if (!condition)
			throw new IllegalStateException(failure);
	}
}
