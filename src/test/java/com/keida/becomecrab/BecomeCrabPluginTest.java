package com.keida.becomecrab;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/** Starts RuneLite with the plugin loaded, for testing. */
public class BecomeCrabPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(BecomeCrabPlugin.class, ClipRecorderPlugin.class);
		RuneLite.main(args);
	}
}
