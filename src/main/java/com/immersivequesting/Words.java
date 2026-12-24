/*
 * Copyright (c) 2026, AoceanP <https://github.com/AoceanP>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.immersivequesting;

import com.immersivequesting.kit.core.Checks;
import com.immersivequesting.kit.core.Motion;
import com.immersivequesting.kit.paint.Colours;
import com.immersivequesting.kit.paint.HdPainter;
import com.immersivequesting.kit.particles.Particles;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntFunction;

/**
 * The words of the HD look: "Quest complete!" pops in over you, a golden light writes the quest's name under it, and
 * what you got is listed beside you.
 */
final class Words
{
	/** The most rows in the list. The oldest goes when there's one too many. */
	static final int MOST_ROWS = 9;
	/** How high the foot of the open book is. The title goes just under it, however far the camera is. */
	static final double TITLE_HEIGHT = 245;
	/** How far below that spot the title's line is, in pixels. */
	static final int TITLE_DROP = 14;
	/** How long it takes to pop in, in seconds. */
	static final double POP_SECONDS = 0.28;
	/** How long the title takes to fade in, in seconds. */
	static final double FADE_IN_SECONDS = 0.15;
	/** How long the title takes to fade out, in seconds. */
	static final double FADE_OUT_SECONDS = 0.45;
	/** When the light starts to write the name, in seconds after the title. */
	static final double PEN_AFTER = 0.25;
	/** How long it writes, in seconds. */
	static final double PEN_SECONDS = 0.7;
	/** How far below the title the name's line is, in pixels. */
	static final int NAME_DROP = 20;
	/** How far below the title the thin line under the name is, in pixels. */
	static final int UNDERLINE_DROP = 26;
	/** How white the name is. */
	static final double NAME_WHITE = 0.28;
	/** How much is shown before the first letter, for its dark edge, in pixels. */
	static final int PEN_MARGIN = 4;
	/** How high the strip is that the pen has written on, in pixels. */
	static final int PEN_ROOM = 30;
	/** How strong the underline is, next to the name. */
	static final double UNDERLINE_STRENGTH = 0.8;
	/** How dark the edge round the name is. */
	static final double NAME_EDGE = 0.75;
	/** The nearest words come to the edge of the game, in pixels. */
	static final int EDGE_PIXELS = 8;
	/** The nearest they come to the top of the game, in pixels. */
	static final int TOP_PIXELS = 16;
	/** How high the first row of the list is. */
	static final double LIST_HEIGHT = 168;
	/** How far beside you the list is. */
	static final double LIST_SIDE = 46;
	/** How far a row slides in, in pixels. */
	static final double ROW_SLIDE = 26;
	/** How tall a row is, in pixels. */
	static final int ROW_PIXELS = 23;
	/** How long a row takes to slide in, in seconds. */
	static final double ROW_IN_SECONDS = 0.25;
	/** How long a row takes to fade out, in seconds. */
	static final double ROW_OUT_SECONDS = 0.4;
	/** How long a row shows at least, in seconds. */
	static final double ROW_SECONDS = 2;
	/** The space between an item's picture and its words, in pixels. */
	static final int ICON_GAP = 4;
	/** How far above the words' line the middle of a picture is, in pixels. */
	static final int ICON_RISE = 5;
	/** How white a row without a picture is. */
	static final double ROW_WHITE = 0.4;
	/** The edge round the name. */
	private static final BasicStroke EDGE_STROKE = new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	/** The line under the name. */
	private static final BasicStroke UNDERLINE_STROKE = new BasicStroke(1.2f);

	/** One thing you got. */
	static final class Row
	{
		/** What it says. */
		final String text;
		/** The item whose picture it shows, or 0 for none. */
		private final int itemId;
		/** How long it has been showing, in seconds. */
		private double age;

		/** Holds the words. */
		private Row(String text, int itemId)
		{
			this.text = Checks.notNull(text, "text");
			this.itemId = itemId;
		}
	}

	/** Where you are. */
	private final You you;
	/** Which way the camera looks. */
	private final Camera camera;
	/** What you got, oldest first. */
	private final List<Row> rows = new ArrayList<>();
	/** The title, or null when there's none. */
	private String title;
	/** The quest's name, or null while it isn't known. */
	private String name;
	/** How long the title has been showing, in seconds. */
	private double titleAge;
	/** How long the title shows, in seconds. */
	private double titleSeconds;
	/** How old the title was when the name was known, in seconds. */
	private double nameFrom;
	/** The colour of the light. */
	private int rgb = Colours.WHITE_RGB;

	/** Joins the parts together. */
	Words(You you, Camera camera)
	{
		this.you = Checks.notNull(you, "you");
		this.camera = Checks.notNull(camera, "camera");
	}

	/** Shows a title for some seconds, with a quest's name under it if name isn't null. */
	void show(String words, String quest, double seconds, int colour)
	{
		title = Checks.notNull(words, "words");
		titleSeconds = Checks.above(seconds, 0, "seconds");
		titleAge = 0;
		rgb = colour;
		name = null;
		write(quest);
	}

	/** Writes a quest's name under the title. */
	void write(String quest)
	{
		name = quest;
		nameFrom = Math.max(PEN_AFTER, titleAge);
	}

	/** Lists something you got. itemId is 0 for XP. */
	void list(String text, int itemId, int colour)
	{
		if (rows.size() >= MOST_ROWS)
		{
			rows.remove(0);
		}
		rgb = title == null ? colour : rgb;
		rows.add(new Row(text, itemId));
	}

	/** Ages everything and takes away what's finished. */
	void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		titleAge += step;
		if (title != null && titleAge >= titleSeconds)
		{
			title = null;
			name = null;
		}
		for (Row row : rows)
		{
			row.age += step;
		}
		rows.removeIf(row -> left(row) <= 0);
	}

	/** How long a row has left, in seconds. The list stays as long as the title does. */
	private double left(Row row)
	{
		return Math.max(title == null ? 0 : titleSeconds - titleAge, ROW_SECONDS - row.age);
	}

	/** Draws all the words. */
	void draw(Graphics2D g, HdPainter painter, Font font, IntFunction<BufferedImage> icons, Rectangle game)
	{
		Composite composite = g.getComposite();
		g.setFont(font);
		Point2D at = painter.project(you.getX(), you.getY(), camera.above(TITLE_HEIGHT));
		double line = at == null ? 0 : Math.max(game.getMinY() + TOP_PIXELS, at.getY() + TITLE_DROP);
		if (at != null && title != null)
		{
			drawTitle(g, at.getX(), line, game);
			drawName(g, painter, at.getX(), line, game);
		}
		Point2D beside = rows.isEmpty() ? null : painter.project(you.getX(), you.getY(), LIST_HEIGHT);
		if (at != null && beside != null)
		{
			// The list always starts below the name's line, so it can't cover the name in a small window.
			double top = Math.max(beside.getY(), line + UNDERLINE_DROP + ROW_PIXELS);
			double x = beside.getX() + LIST_SIDE * painter.scaleAt(you.getX(), you.getY(), LIST_HEIGHT, beside.getX(),
				beside.getY());
			int widest = rows.stream().mapToInt(row -> g.getFontMetrics().stringWidth(row.text)
				+ before(icon(row, icons))).max().orElse(0);
			double left = inside(x, game.getMinX() + EDGE_PIXELS, game.getMaxX() - EDGE_PIXELS - widest);
			for (int i = 0; i < rows.size(); i++)
			{
				drawRow(g, rows.get(i), icon(rows.get(i), icons), left, top + i * ROW_PIXELS);
			}
		}
		g.setComposite(composite);
	}

	/** How strongly the title shows now. */
	private double titleStrength()
	{
		return Motion.smooth(titleAge / FADE_IN_SECONDS)
			* Motion.smooth((titleSeconds - titleAge) / FADE_OUT_SECONDS);
	}

	/** Makes what's drawn next see-through. */
	private static void solid(Graphics2D g, double strength)
	{
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Motion.clamp(strength)));
	}

	/** Draws words with a small shadow. */
	private static void say(Graphics2D g, String words, int x, int y, int colour)
	{
		g.setColor(Colours.colour(Colours.BLACK_RGB, 1));
		g.drawString(words, x + 1, y + 1);
		g.setColor(Colours.colour(colour, 1));
		g.drawString(words, x, y);
	}

	/** Draws the title. It pops in a bit too big, then settles. */
	private void drawTitle(Graphics2D g, double x, double y, Rectangle game)
	{
		double v = Motion.clamp(titleAge / POP_SECONDS) - 1;
		double scale = 1 + 2.7 * v * v * v + 1.7 * v * v;
		if (!(scale > 0))
		{
			return;
		}
		int wide = g.getFontMetrics().stringWidth(title);
		AffineTransform saved = g.getTransform();
		solid(g, titleStrength());
		g.translate(inside(x, game.getMinX() + wide / 2.0 + EDGE_PIXELS, game.getMaxX() - wide / 2.0 - EDGE_PIXELS), y);
		g.scale(scale, scale);
		say(g, title, -wide / 2, 0, Colours.WHITE_RGB);
		g.setTransform(saved);
	}

	/** Draws as much of the quest's name as is written, with the light that writes it. */
	private void drawName(Graphics2D g, HdPainter painter, double middle, double y, Rectangle game)
	{
		if (name == null || titleAge < nameFrom)
		{
			return;
		}
		int wide = g.getFontMetrics().stringWidth(name);
		int x = (int) Math.round(inside(middle - wide / 2.0, game.getMinX() + EDGE_PIXELS,
			game.getMaxX() - EDGE_PIXELS - wide));
		int line = (int) Math.round(y) + NAME_DROP;
		double done = Motion.clamp((titleAge - nameFrom) / PEN_SECONDS);
		double strength = titleStrength();
		Shape clip = g.getClip();
		g.clip(new Rectangle2D.Double(x - PEN_MARGIN, line - NAME_DROP + 2, wide * done + PEN_MARGIN, PEN_ROOM));
		solid(g, strength);
		g.setStroke(EDGE_STROKE);
		g.setColor(Colours.colour(Colours.BLACK_RGB, NAME_EDGE));
		g.draw(g.getFont().createGlyphVector(g.getFontRenderContext(), name).getOutline(x, line));
		g.setColor(Colours.colour(HdBits.paler(rgb, NAME_WHITE), 1));
		g.drawString(name, x, line);
		g.setClip(clip);
		solid(g, strength * UNDERLINE_STRENGTH);
		g.setStroke(UNDERLINE_STROKE);
		g.setColor(Colours.colour(rgb, 1));
		int under = line - NAME_DROP + UNDERLINE_DROP;
		g.draw(new Line2D.Double(x, under, x + wide * done, under));
		solid(g, 1);
		if (done < 1)
		{
			painter.light(g, x + wide * done, line - 6 + Math.sin(titleAge * 40) * 5, 7, HdBits.paler(rgb, 0.4), 1);
		}
	}

	/** A row's picture, or null if it has none. */
	private static BufferedImage icon(Row row, IntFunction<BufferedImage> icons)
	{
		return row.itemId > 0 ? icons.apply(row.itemId) : null;
	}

	/** How much room a picture takes before the words, in pixels. */
	private static int before(BufferedImage icon)
	{
		return icon == null ? 0 : icon.getWidth() + ICON_GAP;
	}

	/** Draws one row of the list. */
	private void drawRow(Graphics2D g, Row row, BufferedImage icon, double x, double y)
	{
		double in = Motion.clamp(row.age / ROW_IN_SECONDS);
		int left = (int) Math.round(x - (1 - Motion.easeOut(in)) * ROW_SLIDE);
		int line = (int) Math.round(y);
		solid(g, Motion.smooth(in) * Motion.clamp(left(row) / ROW_OUT_SECONDS));
		if (icon != null)
		{
			g.drawImage(icon, left, line - ICON_RISE - icon.getHeight() / 2, null);
		}
		say(g, row.text, left + before(icon), line, row.itemId > 0 ? Colours.WHITE_RGB : HdBits.paler(rgb, ROW_WHITE));
	}

	/** Keeps a number between two others. If there's no room, it goes in the middle. */
	static double inside(double value, double low, double high)
	{
		return low > high ? (low + high) / 2 : Math.max(low, Math.min(high, value));
	}

	/** The title showing now, or null. */
	String getTitle()
	{
		return title;
	}

	/** The quest's name under it, or null. */
	String getName()
	{
		return name;
	}

	/** What the list says now. */
	List<Row> getRows()
	{
		return Collections.unmodifiableList(rows);
	}

	/** Whether nothing shows. */
	boolean isQuiet()
	{
		return title == null && rows.isEmpty();
	}

	/** Takes all the words away. */
	void clear()
	{
		title = null;
		name = null;
		rows.clear();
	}
}
