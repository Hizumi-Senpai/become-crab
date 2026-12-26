package com.keida.becomecrab;

import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.kit.KitType;

/**
 * Puts crab parts on a player on your screen, and the real gear back after.
 * Whole crabs are drawn by {@link BigCrab}. Client thread only.
 */
final class CrabCostume
{
	private static final int NONE = -1;
	private static final int BARE = 0;

	private Player wearer;
	/** What the game put in a slot that we changed, by slot. */
	private final Integer[] real = new Integer[KitType.values().length];
	private final int[] ours = new int[KitType.values().length];

	/** Makes the player look right. Safe to call every tick. */
	void wear(Player me, CrabLook look)
	{
		PlayerComposition looks = me.getPlayerComposition();
		if (looks == null)
		{
			return;
		}
		if (me != wearer)
		{
			forget();
			wearer = me;
		}
		if (disguised(me))
		{
			return;
		}
		int[] slots = looks.getEquipmentIds();
		boolean changed = dress(slots, KitType.HANDS, look.claw ? worn(ItemID.HUNDRED_PIRATE_CRAB_SHELL_GAUNTLET) : null);
		changed |= dress(slots, KitType.HEAD, look.helmet ? worn(ItemID.HUNDRED_PIRATE_CRAB_SHELL_HELM) : null);
		changed |= dress(slots, KitType.HAIR, look.helmet ? BARE : null);
		if (changed)
		{
			looks.setHash();
		}
	}

	/** The game itself turned this player into something else, like a monkey. */
	static boolean disguised(Player player)
	{
		PlayerComposition looks = player.getPlayerComposition();
		return looks != null && looks.getTransformedNpcId() != NONE;
	}

	/** Throws the arms up. Leaves a player alone who is something else. */
	static void cheer(Player player, boolean again, boolean overSwing)
	{
		int move = AnimationID.EMOTE_CHEER;
		int now = player.getAnimation();
		if (disguised(player) || now == move && !again || now != NONE && now != move && !overSwing)
		{
			return;
		}
		player.setAnimation(move);
		player.setAnimationFrame(0);
	}

	/** That hurt. */
	static void flinch(Player player)
	{
		if (player.getAnimation() == NONE)
		{
			player.setAnimation(AnimationID.HUMAN_UNARMEDBLOCK);
			player.setAnimationFrame(0);
		}
	}

	/** The game's own crab dance. Returns false while you are busy or walking, so try again later. */
	static boolean dance(Player player, boolean overSwing)
	{
		int now = player.getAnimation();
		if (now == AnimationID.HUMAN_EMOTE_CRABDANCE)
		{
			return true;
		}
		if (now != NONE && !overSwing || !standing(player))
		{
			return false;
		}
		player.setAnimation(AnimationID.HUMAN_EMOTE_CRABDANCE);
		player.setAnimationFrame(0);
		return true;
	}

	/** Nobody dances while they walk. */
	static void stopDance(Player player)
	{
		if (player.getAnimation() == AnimationID.HUMAN_EMOTE_CRABDANCE && !standing(player))
		{
			player.setAnimation(NONE);
		}
	}

	private static boolean standing(Player player)
	{
		return player.getPoseAnimation() == player.getIdlePoseAnimation();
	}

	/** The game just sent this player's real look again, so ours is gone. */
	void refreshed(Player me)
	{
		if (me == wearer)
		{
			forget();
			wearer = me;
		}
	}

	private void forget()
	{
		wearer = null;
		java.util.Arrays.fill(real, null);
	}

	private static int worn(int itemId)
	{
		return itemId + PlayerComposition.ITEM_OFFSET;
	}

	private boolean dress(int[] slots, KitType slot, Integer wanted)
	{
		int i = slot.getIndex();
		if (wanted != null && slots[i] != wanted)
		{
			real[i] = slots[i];
			slots[i] = ours[i] = wanted;
			return true;
		}
		if (wanted == null && real[i] != null)
		{
			boolean putBack = slots[i] == ours[i];
			if (putBack)
			{
				slots[i] = real[i];
			}
			real[i] = null;
			return putBack;
		}
		return false;
	}
}
