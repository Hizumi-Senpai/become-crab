package com.keida.becomecrab;

/** One crab, from the moment you see it until it burrows. */
final class CrabFight
{
	/** You must keep hitting for five minutes, the rule other crab counters use too. */
	static final int KILL_TICKS = 500;
	/** No crab stays longer than about ten and a half minutes. */
	private static final int LONGEST_TICKS = 1_100;
	private static final double TICK_SECONDS = 0.6;

	private final int startTick;
	private int firstHitTick = -1;
	private int lastDamageTick = -1;
	private long mine;
	private long everyone;
	private int hits;
	private int misses;
	private int biggestHit;
	private final long[] xp = new long[CrabStyle.values().length];
	private int[] gear = new int[0];

	CrabFight(int startTick)
	{
		this.startTick = startTick;
	}

	void myHit(int tick, int damage)
	{
		if (firstHitTick < 0)
		{
			firstHitTick = tick;
		}
		if (damage <= 0)
		{
			misses++;
			return;
		}
		hits++;
		mine += damage;
		everyone += damage;
		lastDamageTick = tick;
		biggestHit = Math.max(biggestHit, damage);
	}

	void otherHit(int damage)
	{
		everyone += Math.max(0, damage);
	}

	void gained(CrabStyle style, int amount)
	{
		xp[style.ordinal()] += amount;
	}

	/** All combat XP from this crab. */
	long xp()
	{
		long sum = 0;
		for (long part : xp)
		{
			sum += part;
		}
		return sum;
	}

	/** The style that got the most XP, or null before any. */
	CrabStyle style()
	{
		CrabStyle best = null;
		for (CrabStyle style : CrabStyle.values())
		{
			if (xp[style.ordinal()] > (best == null ? 0 : xp[best.ordinal()]))
			{
				best = style;
			}
		}
		return best;
	}

	void wearing(int[] itemIds)
	{
		gear = itemIds;
	}

	int[] gear()
	{
		return gear;
	}

	/** False when so much time went by that this must be another crab. */
	boolean canStillBe(int tick)
	{
		return tick - startTick < LONGEST_TICKS;
	}

	boolean started()
	{
		return firstHitTick >= 0;
	}

	boolean countsAsKill()
	{
		return lastDamageTick - startTick > KILL_TICKS;
	}

	long damage()
	{
		return mine;
	}

	/** Your part of all damage seen on this crab, from 0 to 1. */
	double share()
	{
		return everyone == 0 ? 0 : (double) mine / everyone;
	}

	double accuracy()
	{
		return hits + misses == 0 ? 0 : (double) hits / (hits + misses);
	}

	int biggestHit()
	{
		return biggestHit;
	}

	/** Damage per second since your first swing. */
	double dps(int nowTick)
	{
		return started() ? mine / (Math.max(1, nowTick - firstHitTick + 1) * TICK_SECONDS) : 0;
	}
}
