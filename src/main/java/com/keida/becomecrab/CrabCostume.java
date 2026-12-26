package com.keida.becomecrab;

import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.kit.KitType;

/**
 * Changes how your own character is drawn on your screen, and puts it back.
 * Turning into an NPC works like NPC Morph by osrssniffin (BSD-2-Clause).
 * Client thread only.
 */
final class CrabCostume
{
	private static final int NONE = -1;
	private static final int BARE = 0;

	private Player wearer;
	/** What the game put in a slot that we changed, by slot. */
	private final Integer[] real = new Integer[KitType.values().length];
	private final int[] ours = new int[KitType.values().length];
	private boolean crab;
	private int[] realPoses;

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
		if (!crab && looks.getTransformedNpcId() != NONE)
		{
			return; // The game itself turned you into something, like a monkey.
		}
		int[] slots = looks.getEquipmentIds();
		boolean changed = dress(slots, KitType.HANDS, look.claw ? worn(ItemID.HUNDRED_PIRATE_CRAB_SHELL_GAUNTLET) : null);
		changed |= dress(slots, KitType.HEAD, look.helmet ? worn(ItemID.HUNDRED_PIRATE_CRAB_SHELL_HELM) : null);
		changed |= dress(slots, KitType.HAIR, look.helmet ? BARE : null);
		boolean wanted = look.body == CrabForm.FULL_CRAB;
		if (crab != wanted)
		{
			crab = wanted;
			looks.setTransformedNpcId(crab ? NpcID.HORROR_ROCKCRAB : NONE);
			if (crab)
			{
				realPoses = poses(me);
			}
			else
			{
				setPoses(me, realPoses);
				realPoses = null;
			}
			changed = true;
		}
		if (crab)
		{
			holdPose(me);
		}
		if (changed)
		{
			looks.setHash();
		}
	}

	/** Throws the arms up, or the claws. Leaves a player alone who is something else. */
	static void cheer(Player player, boolean again, boolean overSwing)
	{
		PlayerComposition looks = player.getPlayerComposition();
		int body = looks == null ? NONE : looks.getTransformedNpcId();
		int move = body == NpcID.HORROR_ROCKCRAB ? AnimationID.HORROR_CRAB_ATTACK : AnimationID.EMOTE_CHEER;
		int now = player.getAnimation();
		if (body != NONE && body != NpcID.HORROR_ROCKCRAB || now == move && !again || now != NONE && now != move && !overSwing)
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

	/** Human attacks would break a crab's body, so it pinches instead. */
	void onAnimation(Player me)
	{
		int now = me.getAnimation();
		if (crab && me == wearer && now != NONE && now != AnimationID.HORROR_CRAB_ATTACK)
		{
			me.setAnimation(AnimationID.HORROR_CRAB_ATTACK);
			me.setAnimationFrame(0);
		}
	}

	private void forget()
	{
		wearer = null;
		crab = false;
		realPoses = null;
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

	private void holdPose(Player me)
	{
		int stand = AnimationID.HORROR_CRAB_READY;
		int walk = AnimationID.HORROR_CRAB_WALK;
		if (me.getIdlePoseAnimation() != stand || me.getWalkAnimation() != walk)
		{
			setPoses(me, new int[]{stand, stand, stand, walk, walk, walk, walk, walk});
		}
		int pose = me.getPoseAnimation();
		if (pose != stand && pose != walk)
		{
			me.setPoseAnimation(stand);
			me.setPoseAnimationFrame(0);
		}
	}

	private static int[] poses(Player me)
	{
		return new int[]{me.getIdlePoseAnimation(), me.getIdleRotateLeft(), me.getIdleRotateRight(), me.getWalkAnimation(),
			me.getWalkRotateLeft(), me.getWalkRotateRight(), me.getWalkRotate180(), me.getRunAnimation()};
	}

	private static void setPoses(Player me, int[] poses)
	{
		me.setIdlePoseAnimation(poses[0]);
		me.setIdleRotateLeft(poses[1]);
		me.setIdleRotateRight(poses[2]);
		me.setWalkAnimation(poses[3]);
		me.setWalkRotateLeft(poses[4]);
		me.setWalkRotateRight(poses[5]);
		me.setWalkRotate180(poses[6]);
		me.setRunAnimation(poses[7]);
		me.setPoseAnimation(poses[0]);
		me.setPoseAnimationFrame(0);
	}
}
