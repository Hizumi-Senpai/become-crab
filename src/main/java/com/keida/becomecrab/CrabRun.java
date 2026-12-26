package com.keida.becomecrab;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.stream.Collectors;

/** One finished crab on the leaderboard, with everything needed to copy it. */
final class CrabRun
{
	private static final int MOST_ITEMS = 14;

	final double dps;
	final long damage;
	final double share;
	final int biggestHit;
	final LocalDate day;
	final CrabStyle style;
	final int level;
	/** Item ids you wore, without empty slots. */
	final int[] gear;

	CrabRun(double dps, long damage, double share, int biggestHit, LocalDate day, CrabStyle style, int level, int[] gear)
	{
		this.dps = dps;
		this.damage = damage;
		this.share = share;
		this.biggestHit = biggestHit;
		this.day = day;
		this.style = style;
		this.level = level;
		this.gear = gear.clone();
	}

	String save()
	{
		return Math.round(dps * 100) + "," + damage + "," + Math.round(share * 10_000) + "," + biggestHit + "," + day.toEpochDay()
			+ "," + style.name() + "," + level + "," + Arrays.stream(gear).mapToObj(String::valueOf).collect(Collectors.joining("."));
	}

	/** Null if the text is damaged. */
	static CrabRun load(String text)
	{
		String[] parts = text.split(",", -1);
		if (parts.length != 8)
		{
			return null;
		}
		try
		{
			long dps = number(parts[0], Integer.MAX_VALUE);
			long damage = number(parts[1], Integer.MAX_VALUE);
			long share = number(parts[2], 10_000);
			int biggestHit = (int) number(parts[3], Integer.MAX_VALUE);
			LocalDate day = LocalDate.ofEpochDay(number(parts[4], 1_000_000));
			CrabStyle style = CrabStyle.valueOf(parts[5]);
			int level = (int) number(parts[6], 126);
			int[] gear = parts[7].isEmpty() ? new int[0]
				: Arrays.stream(parts[7].split("\\.")).limit(MOST_ITEMS).mapToInt(id -> (int) number(id, Integer.MAX_VALUE)).toArray();
			return new CrabRun(dps / 100.0, damage, share / 10_000.0, biggestHit, day, style, level, gear);
		}
		catch (IllegalArgumentException | DateTimeException e)
		{
			return null;
		}
	}

	private static long number(String text, long most)
	{
		long value = Long.parseLong(text);
		if (value < 0 || value > most)
		{
			throw new IllegalArgumentException(text);
		}
		return value;
	}
}
