package com.keida.becomecrab;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Writes pictures as a video file that every player can open (AVI with Motion JPEG). Only for making clips, not part of the plugin. */
final class AviFile
{
	private static final int HEADER_LIST = 4 + 8 + 56 + 8 + 4 + 8 + 56 + 8 + 40;
	private static final int KEY_FRAME = 0x10;

	private AviFile()
	{
	}

	static void write(Path file, List<byte[]> jpegs, int width, int height, double fps) throws IOException
	{
		int movie = 4;
		int biggest = 0;
		for (byte[] jpeg : jpegs)
		{
			movie += 8 + padded(jpeg.length);
			biggest = Math.max(biggest, jpeg.length);
		}
		int index = 16 * jpegs.size();
		int rate = (int) Math.round(fps * 1000);
		ByteArrayOutputStream head = new ByteArrayOutputStream();
		text(head, "RIFF");
		number(head, 4 + 8 + HEADER_LIST + 8 + movie + 8 + index);
		text(head, "AVI LIST");
		number(head, HEADER_LIST);
		text(head, "hdrlavih");
		numbers(head, 56, (int) Math.round(1_000_000 / fps), (int) (biggest * fps), 0, KEY_FRAME, jpegs.size(), 0, 1, biggest, width, height, 0, 0, 0, 0);
		text(head, "LIST");
		number(head, 4 + 8 + 56 + 8 + 40);
		text(head, "strlstrh");
		number(head, 56);
		text(head, "vidsMJPG");
		numbers(head, 0, 0, 0, 1000, rate, 0, jpegs.size(), biggest, -1, 0, 0, width | height << 16);
		text(head, "strf");
		numbers(head, 40, 40, width, height, 1 | 24 << 16);
		text(head, "MJPG");
		numbers(head, width * height * 3, 0, 0, 0, 0);
		text(head, "LIST");
		number(head, movie);
		text(head, "movi");
		try (OutputStream out = Files.newOutputStream(file))
		{
			head.writeTo(out);
			for (byte[] jpeg : jpegs)
			{
				text(out, "00dc");
				number(out, jpeg.length);
				out.write(jpeg);
				out.write(new byte[padded(jpeg.length) - jpeg.length]);
			}
			text(out, "idx1");
			number(out, index);
			int at = 4;
			for (byte[] jpeg : jpegs)
			{
				text(out, "00dc");
				numbers(out, KEY_FRAME, at, jpeg.length);
				at += 8 + padded(jpeg.length);
			}
		}
	}

	private static int padded(int length)
	{
		return length + (length & 1);
	}

	private static void text(OutputStream out, String text) throws IOException
	{
		out.write(text.getBytes(StandardCharsets.US_ASCII));
	}

	private static void numbers(OutputStream out, int... values) throws IOException
	{
		for (int value : values)
		{
			number(out, value);
		}
	}

	private static void number(OutputStream out, int value) throws IOException
	{
		out.write(value);
		out.write(value >> 8);
		out.write(value >> 16);
		out.write(value >> 24);
	}
}
