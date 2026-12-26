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
	private CrabForm body;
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
		if (body == null && looks.getTransformedNpcId() != NONE)
		{
			return; // The game itself turned you into something, like a monkey.
		}
		int[] slots = looks.getEquipmentIds();
		boolean changed = dress(slots, KitType.HANDS, look.claw ? worn(ItemID.HUNDRED_PIRATE_CRAB_SHELL_GAUNTLET) : null);
		changed |= dress(slots, KitType.HEAD, look.helmet ? worn(ItemID.HUNDRED_PIRATE_CRAB_SHELL_HELM) : null);
		changed |= dress(slots, KitType.HAIR, look.helmet ? BARE : null);
		if (body != look.body)
		{
			if (body == null)
			{
				realPoses = poses(me);
			}
			body = look.body;
			looks.setTransformedNpcId(body == null ? NONE : npc(body));
			if (body == null)
			{
				setPoses(me, realPoses);
				realPoses = null;
			}
			changed = true;
		}
		if (body != null)
		{
			holdPose(me);
		}
		if (changed)
		{
			looks.setHash();
		}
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
		if (body != null && me == wearer && now != NONE && now != attack(body))
		{
			me.setAnimation(attack(body));
			me.setAnimationFrame(0);
		}
	}

	private void forget()
	{
		wearer = null;
		body = null;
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

	private static int npc(CrabForm body)
	{
		return body == CrabForm.GEMSTONE_CRAB ? NpcID.GEMSTONE_CRAB : NpcID.HORROR_ROCKCRAB;
	}

	private static int stand(CrabForm body)
	{
		return body == CrabForm.GEMSTONE_CRAB ? AnimationID.CRAB_BOSS_IDLE : AnimationID.HORROR_CRAB_READY;
	}

	private static int walk(CrabForm body)
	{
		return body == CrabForm.GEMSTONE_CRAB ? AnimationID.CRAB_BOSS_IDLE : AnimationID.HORROR_CRAB_WALK;
	}

	private static int attack(CrabForm body)
	{
		return body == CrabForm.GEMSTONE_CRAB ? AnimationID.CRAB_BOSS_ATTACK : AnimationID.HORROR_CRAB_ATTACK;
	}

	private void holdPose(Player me)
	{
		int stand = stand(body);
		int walk = walk(body);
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
