package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.time.LocalDate;
import java.util.Set;
import org.junit.Test;

public class CrabRecordsTest
{
	private static final LocalDate DAY = LocalDate.of(2026, 12, 26);

	private static CrabRun run(double dps)
	{
		return new CrabRun(dps, (long) (dps * 600), 0.1234, DAY);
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
	}

	@Test
	public void skipsDamagedSaves()
	{
		CrabRecords records = new CrabRecords();
		for (String bad : new String[]{null, "", ";;", "1,2", "a,b,c,d", "-1,2,3,4", "1,2,99999,4", "1,2,3,99999999999999999", "1,2,3,999999999999999999999"})
		{
			records.loadBoard(bad);
			assertTrue(String.valueOf(bad), records.board().isEmpty());
		}
		records.loadBoard("junk;850,5100,1000,20000");
		assertEquals(1, records.board().size());
	}

	@Test
	public void readsTheWinnersMessage()
	{
		Set<String> names = BecomeCrabPlugin.names("Zezima, Crab Lord, & Iron\u00A0Pinch!");
		assertTrue(names.contains("zezima") && names.contains("crab lord") && names.contains("iron pinch"));
		assertFalse(names.contains("crab"));
		assertTrue(BecomeCrabPlugin.names("Sandy and Rocky!").contains("sandy"));
	}
}
