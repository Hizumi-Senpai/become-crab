package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.lang.reflect.Proxy;
import net.runelite.api.*;
import org.junit.Test;

public class CrabMovesTest
{
	/** Every frame lifts a leg this far, no matter how big the crab is, like the game's own moves. */
	private static final float LIFT = 100;
	private static final int REAL_WIDTH = 128;

	/** A model of three points, which can be resized like a real one. */
	private static Model model(float... heights)
	{
		return (Model) Proxy.newProxyInstance(Model.class.getClassLoader(), new Class<?>[]{Model.class}, (self, method, args) ->
		{
			switch (method.getName())
			{
				case "getVerticesY":
					return heights;
				case "scale":
					for (int i = 0; i < heights.length; i++)
					{
						heights[i] = heights[i] * (int) args[1] / 128;
					}
					return self;
				case "equals":
					return self == args[0];
				default:
					throw new UnsupportedOperationException(method.getName());
			}
		});
	}

	private static Client client(boolean posable)
	{
		NPCComposition crab = Fakes.of(NPCComposition.class, Fakes.map("WidthScale", REAL_WIDTH, "HeightScale", REAL_WIDTH));
		Animation move = Fakes.of(Animation.class, Fakes.map("Id", 1));
		return (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class}, (self, method, args) ->
		{
			switch (method.getName())
			{
				case "getNpcDefinition":
					return crab;
				case "loadAnimation":
					return move;
				case "applyTransformations":
					if (!posable)
					{
						return args[0];
					}
					float[] still = ((Model) args[0]).getVerticesY();
					return model(still[0], still[1], still[2] - LIFT);
				default:
					return null;
			}
		});
	}

	@Test
	public void aSmallCrabIsTheMovingCrabInMiniature()
	{
		Model full = model(0, -200, -400);
		for (int percent : new int[]{15, 35, 100, 180})
		{
			CrabMoves moves = new CrabMoves(client(true), CrabForm.GEMSTONE_CRAB, percent, 1, null);
			for (int frame = 0; frame < 3; frame++)
			{
				float[] small = moves.animate(full).getVerticesY();
				float size = REAL_WIDTH * percent / 100 / 128f;
				assertArrayEquals("size " + percent, new float[]{0, -200 * size, (-400 - LIFT) * size}, small, 0.01f);
				assertArrayEquals("the crab it came from stays whole", new float[]{0, -200, -400}, full.getVerticesY(), 0);
			}
		}
	}

	@Test
	public void neverResizesTheModelItself()
	{
		Model full = model(0, -200, -400);
		assertSame(full, new CrabMoves(client(false), CrabForm.GEMSTONE_CRAB, 35, 1, null).animate(full));
		assertArrayEquals(new float[]{0, -200, -400}, full.getVerticesY(), 0);
	}
}
