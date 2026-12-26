package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class AviFileTest
{
	@Test
	public void writesAVideo() throws Exception
	{
		List<byte[]> pictures = new ArrayList<>();
		for (int i = 0; i < 30; i++)
		{
			BufferedImage image = new BufferedImage(160, 90, BufferedImage.TYPE_INT_RGB);
			Graphics2D graphics = image.createGraphics();
			graphics.setColor(Color.RED);
			graphics.fillOval(i * 4, 30, 30, 30);
			graphics.dispose();
			pictures.add(ClipRecorderPlugin.jpeg(image));
		}
		Path file = Files.createTempFile("crab", ".avi");
		AviFile.write(file, pictures, 160, 90, 14.7);
		byte[] bytes = Files.readAllBytes(file);
		assertEquals("the size in the header fits", bytes.length - 8, ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).getInt(4));
		String copy = System.getProperty("crabClipTest");
		if (copy != null)
		{
			Files.write(java.nio.file.Paths.get(copy), bytes);
		}
		Files.delete(file);
	}

	/** The recorder starts scenes by name, so the names must exist. */
	@Test
	public void theScenesExist() throws Exception
	{
		for (Method method : new Method[]{BecomeCrabPlugin.class.getDeclaredMethod("summon"),
			BecomeCrabPlugin.class.getDeclaredMethod("say", List.class, int.class),
			BecomeCrabPlugin.class.getDeclaredMethod("startChat", net.runelite.api.NPC.class, String.class)})
		{
			assertNotNull(method);
		}
		assertNotNull(BecomeCrabPlugin.class.getDeclaredMethod("look"));
		assertNotNull(WelcomeShow.class.getDeclaredField("tick"));
		assertNotNull(CrabPanel.class.getDeclaredField("openForm"));
		for (String field : new String[]{"ritual", "chat", "talker", "burrowTick", "metSon", "panel", "fightBox"})
		{
			assertNotNull(BecomeCrabPlugin.class.getDeclaredField(field));
		}
		assertEquals(WelcomeShow.class, BecomeCrabPlugin.class.getDeclaredField("show").getType());
		assertEquals(net.runelite.api.NPC.class, BecomeCrabPlugin.class.getDeclaredField("crab").getType());
	}
}
