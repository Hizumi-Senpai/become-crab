package com.keida.becomecrab;

import net.runelite.api.*;
import net.runelite.api.gameval.NpcID;

/** Loads the game's own crabs in another size. Client thread only. */
final class CrabModels
{
	private CrabModels()
	{
	}

	private static int npc(CrabForm form)
	{
		switch (form)
		{
			case GEMSTONE_CRAB:
				return NpcID.GEMSTONE_CRAB;
			case RAINBOW_CRAB:
				return NpcID.RAINBOW_CRAB_A;
			case BLUE_CRAB:
				return NpcID.BLUE_CRAB;
			default:
				return NpcID.RED_CRAB;
		}
	}

	/** Null while the game is still loading the model. */
	static Model load(Client client, CrabForm form, int percent)
	{
		NPCComposition crab = client.getNpcDefinition(npc(form));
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
		int wide = crab.getWidthScale() * percent / 100;
		return model.scale(wide, crab.getHeightScale() * percent / 100, wide).light();
	}
}
