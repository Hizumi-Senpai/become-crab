package com.keida.becomecrab;

import static org.junit.Assert.*;
import org.junit.Test;

public class BurrowClockTest
{
	private static int bar(int ticksLeft, int cycle, int scale)
	{
		return (int) Math.ceil((double) ticksLeft * scale / cycle);
	}

	@Test
	public void followsTheRealTimeOnceItSawAStep()
	{
		for (int cycle : new int[]{960, 1000, 1040})
		{
			BurrowClock clock = new BurrowClock();
			assertEquals(-1, clock.secondsLeft());
			for (int left = 777; left > 0; left--)
			{
				clock.tick(bar(left, cycle, 30), 30);
				if (left < 600)
				{
					assertTrue(clock.exact());
					assertEquals("cycle " + cycle + " with " + left + " ticks left", left * 0.6, clock.secondsLeft(), 3);
				}
			}
		}
	}

	@Test
	public void keepsCountingWhenTheBarIsHidden()
	{
		BurrowClock clock = new BurrowClock();
		for (int left = 700; left > 500; left--)
		{
			clock.tick(bar(left, 1000, 30), 30);
		}
		int before = clock.secondsLeft();
		for (int i = 0; i < 50; i++)
		{
			clock.tick(-1, -1);
		}
		assertEquals(before - 30, clock.secondsLeft(), 1);
		assertFalse(clock.exact());
		clock.tick(bar(450, 1000, 30), 30);
		assertEquals("a long gap must not be learned as a long step", 270, clock.secondsLeft(), 20);
	}

	@Test
	public void aNewCrabStartsUnknown()
	{
		BurrowClock clock = new BurrowClock();
		clock.tick(10, 30);
		clock.restart();
		assertEquals(-1, clock.secondsLeft());
		clock.tick(-1, -1);
		assertEquals(-1, clock.secondsLeft());
	}
}
