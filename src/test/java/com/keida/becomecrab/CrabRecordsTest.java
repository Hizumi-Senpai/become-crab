package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.time.LocalDate;
import java.util.Arrays;
import org.junit.Test;

public class CrabRecordsTest
{
	private static final LocalDate DAY = LocalDate.of(2026, 12, 26);

	private static CrabRun run(double dps)
	{
		return new CrabRun(dps, (long) (dps * 600), 0.1234, 42, DAY, CrabStyle.MAGIC, 87, new int[]{4151, 11665, 22981});
	}

	@Test
	public void keepsTheTenBest()
	{
		CrabRecords records = new CrabRecords();
		for (int i = 1; i <= 10; i++)
		{
			assertEquals("each one beats the last", 1, records.add(run(i)));
		}
		assertEquals(0, records.add(run(0.5)));
		assertEquals(6, records.add(run(5.5)));
		assertEquals(10, records.board().size());
		assertEquals(10, records.board().get(0).dps, 0);
		assertEquals(2, records.board().get(9).dps, 0);
	}

	@Test
	public void survivesSavingAndLoading()
	{
		CrabRecords records = new CrabRecords();
		records.add(run(8.25));
		records.add(run(9.5));
		CrabRecords loaded = new CrabRecords();
		loaded.loadBoard(records.saveBoard());
		assertEquals(records.saveBoard(), loaded.saveBoard());
		assertEquals(9.5, loaded.board().get(0).dps, 0);
		assertEquals(0.1234, loaded.board().get(0).share, 0);
		assertEquals(DAY, loaded.board().get(0).day);
		assertEquals(42, loaded.board().get(0).biggestHit);
		assertEquals(CrabStyle.MAGIC, loaded.board().get(0).style);
		assertEquals(87, loaded.board().get(0).level);
		assertArrayEquals(new int[]{4151, 11665, 22981}, loaded.board().get(0).gear);
		CrabRun naked = new CrabRun(1, 1, 1, 1, DAY, CrabStyle.ATTACK, 1, new int[0]);
		assertEquals(0, CrabRun.load(naked.save()).gear.length);
	}

	@Test
	public void skipsDamagedSaves()
	{
		CrabRecords records = new CrabRecords();
		for (String bad : new String[]{null, "", ";;", "1,2", "a,b,c,d,e,f,g,h", "-1,2,3,4,5,MAGIC,7,8", "1,2,99999,4,5,MAGIC,7,8",
			"1,2,3,4,99999999999999999,MAGIC,7,8", "1,2,3,4,5,PINCHING,7,8", "1,2,3,4,5,MAGIC,999,8", "1,2,3,4,5,MAGIC,7,x", "1,2,3,4,5,MAGIC,7,-8"})
		{
			records.loadBoard(bad);
			assertTrue(String.valueOf(bad), records.board().isEmpty());
		}
		records.loadBoard("junk;850,5100,1000,40,20000,RANGED,90,861.10499");
		assertEquals(1, records.board().size());
	}

	@Test
	public void readsTheWinnersMessage()
	{
		assertEquals(Arrays.asList("Zezima", "Crab Lord", "Iron Pinch"), BecomeCrabPlugin.names("Zezima, Crab Lord, & Iron\u00A0Pinch!"));
		assertEquals(Arrays.asList("Sandy", "Rocky"), BecomeCrabPlugin.names("Sandy and Rocky!"));
	}

	@Test
	public void countsVisitsInWords()
	{
		assertEquals("First time", BecomeCrabPlugin.visits(0));
		assertEquals("1 time", BecomeCrabPlugin.visits(1));
		assertEquals("1,234 times", BecomeCrabPlugin.visits(1_234));
	}

	@Test
	public void shortensMoney()
	{
		assertEquals("850 gp", BecomeCrabPlugin.gp(850));
		assertEquals("34k gp", BecomeCrabPlugin.gp(34_999));
		assertEquals("999k gp", BecomeCrabPlugin.gp(999_999));
		assertEquals("1.0m gp", BecomeCrabPlugin.gp(1_000_000));
		assertEquals("12.3m gp", BecomeCrabPlugin.gp(12_399_999));
	}
}
