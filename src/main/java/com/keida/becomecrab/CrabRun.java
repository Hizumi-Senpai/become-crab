package com.keida.becomecrab;

import java.time.LocalDate;

/** One finished crab on your personal leaderboard. */
final class CrabRun
{
	final double dps;
	final long damage;
	final double share;
	final LocalDate day;

	CrabRun(double dps, long damage, double share, LocalDate day)
	{
		this.dps = dps;
		this.damage = damage;
		this.share = share;
		this.day = day;
	}

	String save()
	{
		return Math.round(dps * 100) + "," + damage + "," + Math.round(share * 10_000) + "," + day.toEpochDay();
	}

	/** Null if the text is damaged. */
	static CrabRun load(String text)
	{
		String[] parts = text.split(",");
		if (parts.length != 4)
		{
			return null;
		}
		try
		{
			long dps = Long.parseLong(parts[0]);
			long damage = Long.parseLong(parts[1]);
			long share = Long.parseLong(parts[2]);
			return dps < 0 || damage < 0 || share < 0 || share > 10_000 ? null
				: new CrabRun(dps / 100.0, damage, share / 10_000.0, LocalDate.ofEpochDay(Long.parseLong(parts[3])));
		}
		catch (NumberFormatException | java.time.DateTimeException e)
		{
			return null;
		}
	}
}
