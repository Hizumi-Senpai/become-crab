package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.lang.reflect.Proxy;
import net.runelite.api.*;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.AnimationID;
import org.junit.Test;

public class BigCrabTest
{
	private RuneLiteObject drawn;

	@SuppressWarnings("unchecked")
	private static <T> T game(Class<T> type, Object other, Object... answers)
	{
		java.util.Map<String, Object> known = Fakes.map(answers);
		return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) ->
			known.containsKey(method.getName()) ? known.get(method.getName()) : method.getReturnType().isInstance(self) ? self : other);
	}

	private Client client()
	{
		Model model = game(Model.class, null);
		ModelData parts = game(ModelData.class, null, "getFaceColors", new short[3], "light", model);
		NPCComposition npc = Fakes.of(NPCComposition.class, Fakes.map("Models", new int[]{1}, "WidthScale", 128, "HeightScale", 128));
		return (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class}, (self, method, args) ->
		{
			switch (method.getName())
			{
				case "getNpcDefinition":
					return npc;
				case "loadModelData":
					return parts;
				case "loadAnimation":
					return Fakes.of(Animation.class, Fakes.map("Id", args[0], "FrameLengths", new int[]{5, 5}));
				case "createRuneLiteObject":
					return drawn = new RuneLiteObject((Client) self);
				case "isRuneLiteObjectRegistered":
					return false;
				default:
					return null;
			}
		});
	}

	private int move()
	{
		return drawn.getAnimationController().getAnimation().getId();
	}

	@Test
	public void theFullCrabWalksPinchesAndStandsAgain()
	{
		java.util.Map<String, Object> body = Fakes.map("LocalLocation", new LocalPoint(640, 640, -1), "WorldLocation", new WorldPoint(1200, 3100, 0),
			"CurrentOrientation", 0, "IdlePoseAnimation", 808, "PoseAnimation", 808);
		Player me = Fakes.of(Player.class, body);
		BigCrab crab = new BigCrab(client());
		crab.show(me, CrabForm.FULL_CRAB, 100, true);
		assertTrue(crab.showing());
		assertEquals(AnimationID.HORROR_CRAB_READY, move());
		body.put("PoseAnimation", 819);
		crab.step(me);
		assertEquals(AnimationID.HORROR_CRAB_WALK, move());
		crab.attack();
		crab.step(me);
		assertEquals("no walking off in the middle of a pinch", AnimationID.HORROR_CRAB_ATTACK, move());
		drawn.getAnimationController().tick(11);
		assertEquals(AnimationID.HORROR_CRAB_READY, move());
		crab.step(me);
		assertEquals("still walking", AnimationID.HORROR_CRAB_WALK, move());
		crab.show(me, CrabForm.GEMSTONE_CRAB, 35, true);
		assertEquals("growing up", AnimationID.CRAB_BOSS_IDLE, move());
		crab.step(me);
		assertEquals("this one has no walk in the game", AnimationID.CRAB_BOSS_IDLE, move());
		crab.leave();
		assertFalse(crab.showing());
	}

	@Test
	public void theFullCrabIsBrightOnAnyGround()
	{
		// Mud, stone and moss, from dark to light: 6 bits hue, 3 bits saturation, 7 bits light.
		for (int light : new int[]{0, 20, 40, 60, 100, 127})
		{
			short stone = (short) (10 << 10 | 1 << 7 | light);
			short shell = PetColor.paint(stone, 4, 7, 100, 14);
			assertEquals("orange", 4, shell >> 10 & 63);
			assertEquals("strong color", 7, shell >> 7 & 7);
			assertTrue("lighter, but never white: " + (shell & 127), (shell & 127) >= Math.min(112, light + 14) && (shell & 127) <= 112);
		}
	}
}
