// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.core.profiling;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.function.LongSupplier;

// 每个存档独立创建。所有操作仅在服务端主线程执行，异步耗时在接收结果时单列。
public final class TickProfiler
{
	public enum Module { CARPET, STORAGE, LOGISTICS, FAKEPLAYER, TASK, TRADE }

	public record Summary(int ticks, long calls, long units, long totalNs, double meanNs, long p95Ns, long p99Ns, long maxNs) {}

	static final int CAPACITY = 1200;
	private final Window[] main = new Window[Module.values().length];
	private final Window[] async = new Window[main.length];
	private final Module[] stack = new Module[64];
	private final LongSupplier clock;
	private int depth;
	private long lastChange;
	private int ticks;
	private int cursor;

	public static TickProfiler create(String modules)
	{
		if (modules == null || modules.isBlank())
			return null;

		var enabled = EnumSet.noneOf(Module.class);
		for (String name : modules.split(",", -1))
			enabled.add(Module.valueOf(name.trim().toUpperCase(Locale.ROOT)));
		return new TickProfiler(enabled, System::nanoTime);
	}

	TickProfiler(EnumSet<Module> enabled, LongSupplier clock)
	{
		this.clock = clock;
		for (Module module : enabled)
		{
			this.main[module.ordinal()] = new Window();
			this.async[module.ordinal()] = new Window();
		}
	}

	public boolean enabled(Module module)
	{
		return this.main[module.ordinal()] != null;
	}

	public void begin(Module module)
	{
		if (!enabled(module))
			return;
		if (this.depth == this.stack.length)
			throw new IllegalStateException("Profiler nesting limit exceeded");

		// 只向栈顶累计相邻时间戳的差，跨模块调用和递归都不会重复计时。
		long now = this.clock.getAsLong();
		if (this.depth > 0)
			this.main[this.stack[this.depth - 1].ordinal()].elapsed += now - this.lastChange;
		this.stack[this.depth++] = module;
		this.lastChange = now;
	}

	public void end(Module module, long units)
	{
		Window window = this.main[module.ordinal()];
		if (window == null)
			return;
		if (this.depth == 0 || this.stack[this.depth - 1] != module)
			throw new IllegalStateException("Unbalanced profiler scope: " + module);
		long now = this.clock.getAsLong();
		window.elapsed += now - this.lastChange;
		window.calls++;
		window.units += units;
		this.depth--;
		this.lastChange = now;
	}

	// 异步任务只传回差值和处理量，不把统计缓冲区暴露给工作线程。
	public void recordAsync(Module module, long units, long elapsedNs)
	{
		Window window = this.async[module.ordinal()];
		if (window == null)
			return;
		window.calls++;
		window.units += units;
		window.elapsed += elapsedNs;
	}

	public void finishTick()
	{
		if (this.depth != 0)
			throw new IllegalStateException("Unclosed profiler scope at tick boundary");
		for (int i = 0; i < this.main.length; i++)
		{
			if (this.main[i] != null)
			{
				this.main[i].store(this.cursor);
				this.async[i].store(this.cursor);
			}
		}
		this.ticks = Math.min(this.ticks + 1, CAPACITY);
		this.cursor = (this.cursor + 1) % CAPACITY;
	}

	// 仅按需汇总已结束的 Tick，空闲 Tick 的耗时也计入分布。
	public Summary summary(Module module, boolean asynchronous)
	{
		Window window = (asynchronous ? this.async : this.main)[module.ordinal()];
		if (window == null)
			throw new IllegalArgumentException("Inactive module: " + module);
		int count = this.ticks;
		if (count == 0)
			return new Summary(0, 0, 0, 0, 0, 0, 0, 0);

		long[] sorted = Arrays.copyOf(window.times, count);
		Arrays.sort(sorted);
		long total = 0;
		long calls = 0;
		long units = 0;
		for (int i = 0; i < count; i++)
		{
			total += sorted[i];
			calls += window.callCounts[i];
			units += window.unitCounts[i];
		}
		return new Summary(count, calls, units, total, (double) total / count,
				sorted[(95 * count - 1) / 100], sorted[(99 * count - 1) / 100], sorted[count - 1]);
	}

	private static final class Window
	{
		final long[] times = new long[CAPACITY];
		final long[] callCounts = new long[CAPACITY];
		final long[] unitCounts = new long[CAPACITY];
		long calls;
		long units;
		long elapsed;

		void store(int slot)
		{
			this.times[slot] = this.elapsed;
			this.callCounts[slot] = this.calls;
			this.unitCounts[slot] = this.units;
			this.calls = this.units = this.elapsed = 0;
		}
	}
}
