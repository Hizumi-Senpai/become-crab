package com.keida.becomecrab;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToLongBiFunction;

/**
 * Brings over what you did before you had this plugin. RuneLite keeps these
 * numbers when you remove the plugin that counted them. This only reads them.
 */
final class OldCounts
{
	/** Gemstone Crab by GIM Serenity and Pino. */
	private static final String GEMSTONE_CRAB = "gemstonecrab";
	/** Gemstone Crab KC by LuluMoxie. */
	private static final String GEMSTONE_CRAB_KC = "gemstonecrabkc";

	private OldCounts()
	{
	}

	/**
	 * Takes each number that is higher than yours. Never adds them up, because
	 * two plugins that ran together counted the same crabs. Returns true if
	 * anything changed.
	 */
	static boolean bringOver(CrabRecords mine, ToLongBiFunction<String, String> saved)
	{
		long before = sum(mine);
		mine.kills = (int) Math.max(mine.kills, Math.max(saved.applyAsLong(GEMSTONE_CRAB, "crabCount"), saved.applyAsLong(GEMSTONE_CRAB_KC, "killCount")));
		mine.topFinishes = (int) Math.max(mine.topFinishes,
			Math.max(saved.applyAsLong(GEMSTONE_CRAB, "top3Count"), saved.applyAsLong(GEMSTONE_CRAB_KC, "top3Count")));
		mine.xp = Math.max(mine.xp, saved.applyAsLong(GEMSTONE_CRAB, "cumulativeXp"));
		mine.shells = (int) Math.max(mine.shells, saved.applyAsLong(GEMSTONE_CRAB, "minedCount"));
		mine.failedShells = (int) Math.max(mine.failedShells, saved.applyAsLong(GEMSTONE_CRAB, "failedMiningCount"));
		mine.allGems = (int) Math.max(mine.allGems, saved.applyAsLong(GEMSTONE_CRAB, "gemsMined"));
		for (CrabGem gem : CrabGem.values())
		{
			mine.gems[gem.ordinal()] = (int) Math.max(mine.gems[gem.ordinal()], saved.applyAsLong(GEMSTONE_CRAB, gem.key));
		}
		return sum(mine) > before;
	}

	private static long sum(CrabRecords records)
	{
		long sum = records.xp + records.kills + records.topFinishes + records.shells + records.failedShells + records.allGems;
		for (int gems : records.gems)
		{
			sum += gems;
		}
		return sum;
	}

	/** Like "137 crabs, 1,234,567 XP and 12 top 3 finishes". */
	static String inWords(CrabRecords records)
	{
		List<String> parts = new ArrayList<>();
		add(parts, records.kills, "crab", "crabs");
		add(parts, records.xp, "XP", "XP");
		add(parts, records.topFinishes, "top 3 finish", "top 3 finishes");
		add(parts, records.allGems, "gem", "gems");
		if (parts.size() < 2)
		{
			return parts.isEmpty() ? "your mining tries" : parts.get(0);
		}
		String last = parts.remove(parts.size() - 1);
		return String.join(", ", parts) + " and " + last;
	}

	private static void add(List<String> parts, long count, String one, String many)
	{
		if (count > 0)
		{
			parts.add(String.format("%,d %s", count, count == 1 ? one : many));
		}
	}
}
