package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class OldCountsTest
{
	private final Map<String, Long> saved = new HashMap<>();
	private final CrabRecords mine = new CrabRecords();

	private boolean bringOver()
	{
		return OldCounts.bringOver(mine, (group, key) -> saved.getOrDefault(group + "." + key, 0L));
	}

	@Test
	public void takesEverythingFromTheGemstoneCrabPlugin()
	{
		saved.put("gemstonecrab.crabCount", 137L);
		saved.put("gemstonecrab.top3Count", 12L);
		saved.put("gemstonecrab.cumulativeXp", 2_000_000_000L);
		saved.put("gemstonecrab.minedCount", 40L);
		saved.put("gemstonecrab.failedMiningCount", 3L);
		saved.put("gemstonecrab.gemsMined", 90L);
		long count = 1;
		for (CrabGem gem : CrabGem.values())
		{
			saved.put("gemstonecrab." + gem.key, count++);
		}
		assertTrue(bringOver());
		assertEquals(137, mine.kills);
		assertEquals(12, mine.topFinishes);
		assertEquals(2_000_000_000L, mine.xp);
		assertEquals(40, mine.shells);
		assertEquals(3, mine.failedShells);
		assertEquals(90, mine.allGems);
		assertArrayEquals(new int[]{1, 2, 3, 4, 5, 6, 7, 8}, mine.gems);
		assertEquals("137 crabs, 2,000,000,000 XP, 12 top 3 finishes and 90 gems", OldCounts.inWords(mine));
		assertFalse("a second time changes nothing", bringOver());
	}

	@Test
	public void takesTheHighestAndNeverAddsUp()
	{
		mine.kills = 50;
		mine.topFinishes = 9;
		saved.put("gemstonecrab.crabCount", 40L);
		saved.put("gemstonecrabkc.killCount", 60L);
		saved.put("gemstonecrab.top3Count", 5L);
		saved.put("gemstonecrabkc.top3Count", 7L);
		assertTrue(bringOver());
		assertEquals(60, mine.kills);
		assertEquals("mine was higher", 9, mine.topFinishes);
	}

	@Test
	public void nothingToBringOver()
	{
		assertFalse(bringOver());
		mine.kills = 1;
		assertEquals("1 crab", OldCounts.inWords(mine));
	}

	@Test
	public void knowsTheGems()
	{
		assertEquals(CrabGem.RED_TOPAZ, CrabGem.in("You mine an uncut red topaz."));
		assertEquals(CrabGem.DRAGONSTONE, CrabGem.in("You mine an uncut dragonstone."));
		assertEquals(CrabGem.OPAL, CrabGem.in("You mine an uncut Opal."));
		assertNull(CrabGem.in("You mine an uncut onyx."));
	}
}
