package com.keida.becomecrab;

import static org.junit.Assert.*;
import org.junit.Test;

public class CrabFightTest
{
	private static final double CLOSE = 1e-9;

	@Test
	public void countsDamageShareAndAccuracy()
	{
		CrabFight fight = new CrabFight(100);
		assertFalse(fight.started());
		assertEquals(0, fight.share(), CLOSE);
		assertEquals(0, fight.dps(200), CLOSE);
		fight.myHit(110, 20);
		fight.myHit(114, 0);
		fight.myHit(118, 10);
		fight.otherHit(70);
		assertEquals(30, fight.damage());
		assertEquals(0.3, fight.share(), CLOSE);
		assertEquals(2 / 3.0, fight.accuracy(), CLOSE);
		assertEquals(20, fight.biggestHit());
		assertEquals("ten ticks are six seconds", 5, fight.dps(119), CLOSE);
	}

	@Test
	public void aKillNeedsMoreThanFiveMinutes()
	{
		CrabFight fight = new CrabFight(100);
		assertFalse(fight.countsAsKill());
		fight.myHit(600, 5);
		assertFalse(fight.countsAsKill());
		fight.myHit(700, 0);
		assertFalse("only real damage counts", fight.countsAsKill());
		fight.myHit(601, 5);
		assertTrue(fight.countsAsKill());
	}
}
