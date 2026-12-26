package com.keida.becomecrab;

import net.runelite.client.party.messages.PartyMemberMessage;

/** Your numbers on this crab. Sent every few seconds while they change. */
class BecomeCrabScore extends PartyMemberMessage
{
	int damage;
	/** Damage per second times 100. */
	int dps;
	/** Your part of the crab times 10,000. */
	int share;
	int biggestHit;

	static BecomeCrabScore of(CrabFight fight, int tick)
	{
		BecomeCrabScore score = new BecomeCrabScore();
		score.damage = (int) fight.damage();
		score.dps = (int) Math.round(fight.dps(tick) * 100);
		score.share = (int) Math.round(fight.share() * 10_000);
		score.biggestHit = fight.biggestHit();
		return score;
	}

	/** DPS alone drops while you stand still, which is not worth a message. */
	boolean same(BecomeCrabScore other)
	{
		return other != null && damage == other.damage && biggestHit == other.biggestHit;
	}
}
