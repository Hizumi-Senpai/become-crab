package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.Map;
import net.runelite.api.Player;
import net.runelite.api.PlayerComposition;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.kit.KitType;
import org.junit.Test;

public class CrabCostumeTest
{
	private static final int CLAW = 7537 + PlayerComposition.ITEM_OFFSET;
	private static final int HELMET = 7539 + PlayerComposition.ITEM_OFFSET;
	private static final CrabLook PARTS = CrabLook.at(100, true, true, true);
	private static final CrabLook CRAB = CrabLook.at(1_000, true, true, true);

	private final int[] slots = new int[]{0, 3001, 3002, 3003, 300, 3005, 301, 302, 303, 304, 305, 306};
	private final Map<String, Object> look = Fakes.map("EquipmentIds", slots, "TransformedNpcId", -1);
	private final Map<String, Object> body = Fakes.map("PlayerComposition", Fakes.of(PlayerComposition.class, look),
		"IdlePoseAnimation", 808, "IdleRotateLeft", 823, "IdleRotateRight", 824, "WalkAnimation", 819, "WalkRotateLeft", 821,
		"WalkRotateRight", 822, "WalkRotate180", 820, "RunAnimation", 824, "PoseAnimation", 808, "Animation", -1);
	private final Player me = Fakes.of(Player.class, body);
	private final CrabCostume costume = new CrabCostume();

	@Test
	public void clawAndHelmetGoOnAndComeOff()
	{
		int[] before = slots.clone();
		costume.wear(me, PARTS);
		assertEquals(CLAW, slots[KitType.HANDS.getIndex()]);
		assertEquals(HELMET, slots[KitType.HEAD.getIndex()]);
		assertEquals("hair would stick through the helmet", 0, slots[KitType.HAIR.getIndex()]);
		int redraws = (int) look.get("calls:setHash");
		costume.wear(me, PARTS);
		assertEquals("no redraw when nothing changed", redraws, look.get("calls:setHash"));
		costume.wear(me, CrabLook.HUMAN);
		assertArrayEquals(before, slots);
	}

	@Test
	public void changingRealGearNeverBringsOldGearBack()
	{
		costume.wear(me, PARTS);
		int[] fresh = {4000, 3001, 3002, 4003, 300, 3005, 301, 302, 0, 4009, 305, 0};
		System.arraycopy(fresh, 0, slots, 0, fresh.length);
		costume.refreshed(me);
		costume.wear(me, PARTS);
		assertEquals(CLAW, slots[KitType.HANDS.getIndex()]);
		costume.wear(me, CrabLook.HUMAN);
		assertArrayEquals(fresh, slots);
	}

	@Test
	public void aRealCrabClawStaysOn()
	{
		slots[KitType.HANDS.getIndex()] = CLAW;
		costume.wear(me, PARTS);
		costume.wear(me, CrabLook.HUMAN);
		assertEquals(CLAW, slots[KitType.HANDS.getIndex()]);
	}

	@Test
	public void turnsIntoACrabAndBack()
	{
		int[] before = slots.clone();
		costume.wear(me, PARTS);
		costume.wear(me, CRAB);
		assertArrayEquals("the parts come off under the shell", before, slots);
		assertEquals(NpcID.HORROR_ROCKCRAB, look.get("TransformedNpcId"));
		assertEquals(AnimationID.HORROR_CRAB_READY, body.get("IdlePoseAnimation"));
		assertEquals(AnimationID.HORROR_CRAB_WALK, body.get("RunAnimation"));

		body.put("Animation", 390);
		costume.onAnimation(me);
		assertEquals("a sword swing becomes a pinch", AnimationID.HORROR_CRAB_ATTACK, body.get("Animation"));

		costume.wear(me, CrabLook.at(10_000, true, true, true));
		assertEquals("the Gemstone Crab is drawn by BigCrab, not by the game", -1, look.get("TransformedNpcId"));

		costume.wear(me, CRAB);
		costume.wear(me, CrabLook.HUMAN);
		assertEquals(-1, look.get("TransformedNpcId"));
		for (Object[] pose : new Object[][]{{"IdlePoseAnimation", 808}, {"IdleRotateLeft", 823}, {"IdleRotateRight", 824}, {"WalkAnimation", 819},
			{"WalkRotateLeft", 821}, {"WalkRotateRight", 822}, {"WalkRotate180", 820}, {"RunAnimation", 824}})
		{
			assertEquals(pose[0].toString(), pose[1], body.get(pose[0]));
		}
		assertArrayEquals(before, slots);
		body.put("Animation", 390);
		costume.onAnimation(me);
		assertEquals("humans swing normally", 390, body.get("Animation"));
	}

	@Test
	public void leavesTheGamesOwnDisguisesAlone()
	{
		look.put("TransformedNpcId", 1462);
		int[] before = Arrays.copyOf(slots, slots.length);
		costume.wear(me, CRAB);
		assertEquals(1462, look.get("TransformedNpcId"));
		assertArrayEquals(before, slots);
		assertEquals(808, body.get("IdlePoseAnimation"));
	}
}
