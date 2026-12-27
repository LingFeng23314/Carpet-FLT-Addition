// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.core.profiling;

import com.flt.carpetaddition.core.profiling.TickProfiler.Summary;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static com.flt.carpetaddition.core.profiling.TickProfiler.Module.CARPET;
import static com.flt.carpetaddition.core.profiling.TickProfiler.Module.TASK;
import static org.junit.jupiter.api.Assertions.*;

class TickProfilerTest
{
	private long now;
	private final TickProfiler profiler = new TickProfiler(EnumSet.of(CARPET, TASK), () -> this.now);

	@Test
	void disabledModulesNeverReadTheClock()
	{
		assertNull(TickProfiler.create(null));
		assertNull(TickProfiler.create("  "));
		assertThrows(IllegalArgumentException.class, () -> TickProfiler.create("carpet,typo"));
		var selected = TickProfiler.create(" carpet, TASK ");
		assertTrue(selected.enabled(CARPET));
		assertTrue(selected.enabled(TASK));

		var filtered = new TickProfiler(EnumSet.of(TASK), () -> fail("Unexpected clock read"));
		assertFalse(filtered.enabled(CARPET));
		filtered.begin(CARPET);
		filtered.end(CARPET, 8);
		filtered.recordAsync(CARPET, 2, 30);
		filtered.finishTick();
		assertThrows(IllegalArgumentException.class, () -> filtered.summary(CARPET, false));
	}

	@Test
	void nestedModulesAndRecursionUseExclusiveTime()
	{
		profiler.begin(CARPET);
		now += 4;
		profiler.begin(TASK);
		now += 7;
		profiler.begin(TASK);
		now += 11;
		profiler.end(TASK, 5);
		now += 1;
		profiler.end(TASK, 4);
		now += 2;
		profiler.end(CARPET, 3);
		profiler.finishTick();
		assertEquals(new Summary(1, 1, 3, 6, 6, 6, 6, 6), profiler.summary(CARPET, false));
		assertEquals(new Summary(1, 2, 9, 19, 19, 19, 19, 19), profiler.summary(TASK, false));
	}

	@Test
	void onlyCompletedTicksAreReportedAndAsyncIsSeparate()
	{
		profiler.recordAsync(CARPET, 3, 10);
		profiler.recordAsync(CARPET, 4, 20);
		assertEquals(0, profiler.summary(CARPET, true).ticks());
		profiler.finishTick();
		profiler.finishTick();
		profiler.recordAsync(CARPET, 100, 200);
		assertEquals(new Summary(2, 2, 7, 30, 15, 30, 30, 30), profiler.summary(CARPET, true));
		assertEquals(new Summary(2, 0, 0, 0, 0, 0, 0, 0), profiler.summary(CARPET, false));
	}

	@Test
	void percentilesUseTickTotalsAndNearestRank()
	{
		for (int i = 1; i <= 100; i++)
		{
			for (int j = 0; j < 2; j++)
			{
				profiler.begin(CARPET);
				now += i;
				profiler.end(CARPET, 5);
			}
			profiler.finishTick();
		}
		assertEquals(new Summary(100, 200, 1000, 10100, 101, 190, 198, 200), profiler.summary(CARPET, false));
	}

	@Test
	void rollingWindowEvictsAllCountersAndKeepsIdleTicks()
	{
		profiler.begin(CARPET);
		now += 10;
		profiler.end(CARPET, 9);
		profiler.recordAsync(CARPET, 3, 8);
		profiler.finishTick();
		for (int i = 0; i < TickProfiler.CAPACITY; i++)
			profiler.finishTick();
		var empty = new Summary(TickProfiler.CAPACITY, 0, 0, 0, 0, 0, 0, 0);
		assertEquals(empty, profiler.summary(CARPET, false));
		assertEquals(empty, profiler.summary(CARPET, true));
	}

	@Test
	void clockWrapAndInvalidScopes()
	{
		now = Long.MAX_VALUE - 1;
		profiler.begin(CARPET);
		now += 5;
		assertThrows(IllegalStateException.class, profiler::finishTick);
		assertThrows(IllegalStateException.class, () -> profiler.end(TASK, 2));
		profiler.end(CARPET, 1);
		assertThrows(IllegalStateException.class, () -> profiler.end(CARPET, 1));
		profiler.finishTick();
		assertEquals(5, profiler.summary(CARPET, false).totalNs());
	}
}
