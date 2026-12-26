package com.keida.becomecrab;

import java.util.Arrays;

/** One player on the live board. Everything comes from other computers, so nothing is trusted. */
final class Crabmate
{
	private static final int MOST_GEAR = 14;

	final long id;
	/** Empty until their card arrives. */
	String name = "";
	int kills;
	CrabLook look = CrabLook.HUMAN;
	CrabStyle style = CrabStyle.ATTACK;
	int level;
	int[] gear = new int[0];
	int damage;
	double dps;
	double share;
	int biggestHit;

	Crabmate(long id)
	{
		this.id = id;
	}

	void read(BecomeCrabCard card, int itemCount)
	{
		name = Names.clean(card.name);
		kills = within(card.kills, 1_000_000);
		look = CrabLook.fromCode(card.look);
		style = CrabStyle.values()[within(card.style, CrabStyle.values().length - 1)];
		level = within(card.level, 126);
		gear = card.gear == null ? new int[0] : Arrays.stream(card.gear).filter(id -> id > 0 && id < itemCount).limit(MOST_GEAR).toArray();
	}

	void read(BecomeCrabScore score)
	{
		damage = within(score.damage, 10_000_000);
		dps = within(score.dps, 100_000) / 100.0;
		share = within(score.share, 10_000) / 10_000.0;
		biggestHit = within(score.biggestHit, 1_000);
	}

	Crabmate copy()
	{
		Crabmate copy = new Crabmate(id);
		copy.name = name;
		copy.kills = kills;
		copy.look = look;
		copy.style = style;
		copy.level = level;
		copy.gear = gear;
		copy.damage = damage;
		copy.dps = dps;
		copy.share = share;
		copy.biggestHit = biggestHit;
		return copy;
	}

	private static int within(int value, int most)
	{
		return Math.max(0, Math.min(most, value));
	}
}
