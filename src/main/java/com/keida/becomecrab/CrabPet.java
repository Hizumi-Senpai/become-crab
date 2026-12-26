package com.keida.becomecrab;

import net.runelite.api.*;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;

/** The crab that follows you. It is drawn on your screen only. Client thread only. */
final class CrabPet
{
	private static final int TILE = Perspective.LOCAL_TILE_SIZE;
	private static final int WALK = 5;
	private static final int RUN = 10;
	private static final int TOO_FAR = TILE * 10;
	private static final int TURN = 64;
	private static final int FULL_CIRCLE = 2048;

	private final Client client;
	private RuneLiteObject crab;
	private CrabForm kind;
	private boolean walking;
	private LocalPoint myTile;
	private LocalPoint goal;

	CrabPet(Client client)
	{
		this.client = client;
	}

	/** Once per game tick: go to the tile you just left. */
	void follow(Player me, CrabForm wanted)
	{
		LocalPoint tile = LocalPoint.fromWorld(client, me.getWorldLocation());
		if (wanted == null || tile == null || !me.getWorldView().isTopLevel())
		{
			leave();
			return;
		}
		if (crab == null || kind != wanted)
		{
			leave();
			Model model = model(wanted);
			if (model == null)
			{
				return; // Not loaded yet, try again next tick.
			}
			crab = client.createRuneLiteObject();
			crab.setModel(model);
			crab.setShouldLoop(true);
			kind = wanted;
			goal = new LocalPoint(tile.getX() - TILE, tile.getY(), tile.getWorldView());
			crab.setLocation(goal, client.getTopLevelWorldView().getPlane());
			crab.setAnimation(client.loadAnimation(AnimationID.HUNTING_CRAB_READY));
			crab.setActive(true);
		}
		else if (!tile.equals(myTile))
		{
			goal = myTile;
		}
		myTile = tile;
	}

	/** Many times per tick: take one small step. */
	void step(Player me)
	{
		if (crab == null || goal == null)
		{
			return;
		}
		LocalPoint at = crab.getLocation();
		int dx = goal.getX() - at.getX();
		int dy = goal.getY() - at.getY();
		int far = Math.max(Math.abs(dx), Math.abs(dy));
		boolean moving = far > 0;
		if (moving)
		{
			int speed = far > TOO_FAR ? far : far > TILE * 3 / 2 ? RUN : WALK;
			crab.setLocation(new LocalPoint(at.getX() + clamp(dx, speed), at.getY() + clamp(dy, speed), at.getWorldView()),
				client.getTopLevelWorldView().getPlane());
			turnTo(dx, dy);
		}
		else
		{
			LocalPoint you = me.getLocalLocation();
			turnTo(you.getX() - at.getX(), you.getY() - at.getY());
		}
		if (moving != walking)
		{
			walking = moving;
			crab.setAnimation(client.loadAnimation(moving ? AnimationID.HUNTING_CRAB_WALK : AnimationID.HUNTING_CRAB_READY));
		}
	}

	void leave()
	{
		if (crab != null)
		{
			crab.setActive(false);
		}
		crab = null;
		kind = null;
		goal = null;
		myTile = null;
		walking = false;
	}

	private void turnTo(int dx, int dy)
	{
		if (dx != 0 || dy != 0)
		{
			crab.setOrientation(turn(crab.getOrientation(), angle(dx, dy)));
		}
	}

	/** Game angle for a direction: south is 0, west 512, north 1024, east 1536. */
	static int angle(int dx, int dy)
	{
		return (int) Math.round(Math.atan2(-dx, -dy) * FULL_CIRCLE / (2 * Math.PI)) & (FULL_CIRCLE - 1);
	}

	/** Turns a little towards the wanted angle, the short way round. */
	static int turn(int from, int to)
	{
		int way = (to - from) & (FULL_CIRCLE - 1);
		if (way > FULL_CIRCLE / 2)
		{
			way -= FULL_CIRCLE;
		}
		return (from + clamp(way, TURN)) & (FULL_CIRCLE - 1);
	}

	private static int clamp(int value, int most)
	{
		return Math.max(-most, Math.min(most, value));
	}

	private Model model(CrabForm form)
	{
		int id = form == CrabForm.RAINBOW_CRAB ? NpcID.RAINBOW_CRAB_A : form == CrabForm.BLUE_CRAB ? NpcID.BLUE_CRAB : NpcID.RED_CRAB;
		int size = form == CrabForm.BABY_CRAB ? 60 : form == CrabForm.BLUE_CRAB ? 80 : 100;
		NPCComposition crab = client.getNpcDefinition(id);
		int[] ids = crab == null ? null : crab.getModels();
		if (ids == null || ids.length == 0)
		{
			return null;
		}
		ModelData[] parts = new ModelData[ids.length];
		for (int i = 0; i < ids.length; i++)
		{
			parts[i] = client.loadModelData(ids[i]);
			if (parts[i] == null)
			{
				return null;
			}
		}
		// Loaded models are shared with the game, so change a copy.
		ModelData model = (parts.length == 1 ? parts[0] : client.mergeModels(parts)).shallowCopy().cloneVertices().cloneColors();
		short[] from = crab.getColorToReplace();
		short[] to = crab.getColorToReplaceWith();
		for (int i = 0; from != null && to != null && i < from.length; i++)
		{
			model.recolor(from[i], to[i]);
		}
		int wide = crab.getWidthScale() * size / 100;
		return model.scale(wide, crab.getHeightScale() * size / 100, wide).light();
	}
}
