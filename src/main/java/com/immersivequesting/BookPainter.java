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
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/** Draws one frame of the storybook: its cover, its pages and what stands on them. */
final class BookPainter
{
	/** How wide a page is. */
	static final double PAGE_WIDE = 74;
	/** Half as deep as a page is. */
	static final double PAGE_DEEP = 50;
	/** How far the cover sticks out. */
	static final double COVER_EDGE = 5;
	/** The colour of the pages. */
	static final int PAPER_RGB = 0xF4E7C6;
	/** A bent page is drawn as this many strips. */
	static final int STRIP_COUNT = 7;
	/** How many lines of writing a page has. */
	static final int LINE_COUNT = 8;
	/** How many corners the star on the cover has, inner ones too. */
	static final int STAR_CORNERS = 16;
	/** The ink on the pages. */
	private static final Color INK_COLOUR = Colours.colour(0x50341A, 0.42);
	/** The edge of a page. */
	private static final Color EDGE_COLOUR = Colours.colour(0x5E4222, 0.55);
	/** The shadow under a piece. */
	static final int SHADOW_RGB = 0x2A1A0A;

	/** Where to draw. */
	private final Graphics2D g;
	/** Draws the light. */
	private final HdPainter painter;
	/** The middle of the book on the screen. */
	private final double middleX;
	/** The middle of the book on the screen. */
	private final double middleY;
	/** How many pixels one of the book's own units is. */
	private final double px;
	/** The colour of the light. */
	private final int rgb;
	/** The colour of the cover. */
	private final int coverRgb;
	/** How far the shut book is moved, so it's always in the middle. */
	private final double shift;
	/** How far open the book is, from 0 to 1. */
	private final double open;

	/** Gets ready to draw a frame. */
	BookPainter(Graphics2D g, HdPainter painter, double middleX, double middleY, double px, double open, int rgb,
		int coverRgb)
	{
		this.g = Checks.notNull(g, "g");
		this.painter = Checks.notNull(painter, "painter");
		this.middleX = middleX;
		this.middleY = middleY;
		this.px = px;
		this.open = open;
		this.rgb = rgb;
		this.coverRgb = coverRgb;
		shift = -PAGE_WIDE / 2 * (1 - open);
	}

	/** Where a spot of the book is on the screen, from left to right. */
	private double screenX(double across)
	{
		return middleX + across * px;
	}

	/** Where a spot of the book is on the screen, from top to bottom. */
	private double screenY(double up, double off)
	{
		return middleY - (up * Figure.LOOK_SIN + off * Figure.LOOK_COS) * px;
	}

	/** Adds a spot of the book to an outline. */
	private void corner(Path2D path, double across, double up, double off)
	{
		if (path.getCurrentPoint() == null)
		{
			path.moveTo(screenX(across), screenY(up, off));
		}
		else
		{
			path.lineTo(screenX(across), screenY(up, off));
		}
	}

	/** A round pen of some thickness. */
	private void pen(double line)
	{
		g.setStroke(new BasicStroke((float) line, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
	}

	/** Draws the whole book, with some pages on their way over. */
	void book(double[] turning)
	{
		painter.soft(g, middleX, middleY - 8 * px, 150 * px, rgb, 0.2 + 0.24 * open);
		double front = Math.PI * open;
		board(0, true);
		if (front > Math.PI / 2)
		{
			board(front, true);
		}
		for (int i = 0; i < 3; i++)
		{
			sheet(0.02, 0.12, i * 2, 0.8 + i * 0.1, i == 2);
		}
		double up = (open - 0.72) / 0.28;
		for (int i = 0; i < 3 && up > 0; i++)
		{
			sheet(Math.PI - 0.02 - (1 - up) * 0.7, -0.12, i * 2 * up, 0.8 + i * 0.1, i == 2);
		}
		double foldX = screenX(shift);
		double foldY = screenY(0, 6);
		painter.stretched(g, foldX, foldY - 26 * px, 34 * px * open, 74 * px * open, 0, rgb, 0.5 * open, false);
		painter.soft(g, foldX, foldY, 34 * px * open, HdBits.paler(rgb, 0.6), 0.6 * open);
		// The page that lies lowest is drawn first, on either side.
		for (int i = turning.length - 1; i >= 0; i--)
		{
			if (turning[i] < 0.5)
			{
				turningPage(turning[i]);
			}
		}
		for (double share : turning)
		{
			if (share >= 0.5)
			{
				turningPage(share);
			}
		}
		if (front <= Math.PI / 2)
		{
			if (front > 0.05)
			{
				sheet(front * 0.96, 0, 5, 0.95, false);
			}
			board(front, false);
		}
	}

	/** Draws the light of the moment it opens. */
	void burst(double burst)
	{
		if (burst > 0 && burst < 1)
		{
			painter.soft(g, middleX, middleY, 110 * px * (1.2 - burst * 0.4), HdBits.paler(rgb, 0.5), 0.6 * burst);
		}
	}

	/** Draws a page on its way over. */
	private void turningPage(double share)
	{
		if (share > 0 && share < 1)
		{
			sheet(0.04 + (Math.PI - 0.08) * Motion.smooth(share), 0.9 * Math.sin(share * Math.PI) * (1 - 2 * share), 4,
				1.02, true);
		}
	}

	/** Draws a flat board of the cover. It lies on the right at 0 and on the left after half a circle. */
	private void board(double turn, boolean inside)
	{
		double wide = PAGE_WIDE + COVER_EDGE;
		double deep = PAGE_DEEP + COVER_EDGE;
		Path2D outline = boardShape(turn, 0, wide, deep);
		g.setColor(Colours.colour(inside ? Colours.shade(coverRgb, 0.8) : coverRgb, 1));
		g.fill(outline);
		g.setColor(Colours.colour(Colours.shade(coverRgb, 0.5), 1));
		pen(1.4 * px);
		g.draw(outline);
		if (inside)
		{
			return;
		}
		g.setColor(Colours.colour(Colours.blend(rgb, 0xB07A20, 0.4), 1));
		pen(1.5 * px);
		g.draw(boardShape(turn, 6, wide - 6, deep - 6));
		Path2D star = new Path2D.Double();
		for (int i = 0; i < STAR_CORNERS; i++)
		{
			double angle = i * Particles.FULL_CIRCLE / STAR_CORNERS;
			double reach = i % 2 == 0 ? 21 : 8;
			boardCorner(star, turn, wide / 2 + 1 + Math.cos(angle) * reach, Math.sin(angle) * reach);
		}
		star.closePath();
		g.setColor(Colours.colour(Colours.blend(rgb, 0xD09A30, 0.25), 1));
		g.fill(star);
		g.setColor(Colours.colour(Colours.shade(coverRgb, 0.5), 1));
		pen(0.8 * px);
		g.draw(star);
	}

	/** Adds a spot of a turned board to an outline. */
	private void boardCorner(Path2D path, double turn, double out, double up)
	{
		corner(path, shift + out * Math.cos(turn), up, out * Math.sin(turn) - 2);
	}

	/** A box on a turned board. */
	private Path2D boardShape(double turn, double from, double to, double deep)
	{
		Path2D box = new Path2D.Double();
		boardCorner(box, turn, from, -deep);
		boardCorner(box, turn, to, -deep);
		boardCorner(box, turn, to, deep);
		boardCorner(box, turn, from, deep);
		box.closePath();
		return box;
	}

	/** Draws a page as a bent strip. bend lifts its middle. */
	private void sheet(double turn, double bend, double low, double bright, boolean written)
	{
		double[] outs = new double[STRIP_COUNT + 1];
		double[] offs = new double[STRIP_COUNT + 1];
		outs[0] = shift;
		offs[0] = low;
		pen(0.7);
		for (int i = 0; i < STRIP_COUNT; i++)
		{
			double angle = turn + bend * (1 - 2 * (i + 0.5) / STRIP_COUNT);
			outs[i + 1] = outs[i] + Math.cos(angle) * PAGE_WIDE / STRIP_COUNT;
			offs[i + 1] = offs[i] + Math.sin(angle) * PAGE_WIDE / STRIP_COUNT;
			Path2D strip = new Path2D.Double();
			corner(strip, outs[i], -PAGE_DEEP, offs[i]);
			corner(strip, outs[i + 1], -PAGE_DEEP, offs[i + 1]);
			corner(strip, outs[i + 1], PAGE_DEEP, offs[i + 1]);
			corner(strip, outs[i], PAGE_DEEP, offs[i]);
			strip.closePath();
			double lit = bright * (0.8 + 0.2 * Math.abs(Math.cos(angle - 0.3))) * (i == 0 ? 0.88 : 1);
			g.setColor(Colours.colour(Colours.shade(PAPER_RGB, lit), 1));
			g.fill(strip);
			g.draw(strip);
		}
		if (written)
		{
			writing(outs, offs);
		}
		Path2D edge = new Path2D.Double();
		for (int i = 0; i <= STRIP_COUNT; i++)
		{
			corner(edge, outs[i], -PAGE_DEEP, offs[i]);
		}
		for (int i = STRIP_COUNT; i >= 0; i--)
		{
			corner(edge, outs[i], PAGE_DEEP, offs[i]);
		}
		edge.closePath();
		g.setColor(EDGE_COLOUR);
		pen(0.8 * px);
		g.draw(edge);
	}

	/** Draws the lines of writing on a page. */
	private void writing(double[] outs, double[] offs)
	{
		Path2D lines = new Path2D.Double();
		for (int row = 0; row < LINE_COUNT; row++)
		{
			double up = 38 - row * 10.6;
			int end = row == LINE_COUNT - 1 ? 4 : STRIP_COUNT - 1;
			lines.moveTo(screenX(outs[1]), screenY(up, offs[1] + 0.6));
			for (int i = 2; i <= end; i++)
			{
				lines.lineTo(screenX(outs[i]), screenY(up, offs[i] + 0.6));
			}
		}
		g.setColor(INK_COLOUR);
		pen(1.1 * px);
		g.draw(lines);
	}

	/** Draws a model that stands on the pages. up is how far it has stood up, and a bit more on the way. */
	void piece(StoryPiece piece, double up, double age)
	{
		Figure figure = piece.getFigure();
		if (figure == null)
		{
			return;
		}
		double x = screenX(piece.across);
		double y = screenY(piece.up, 4);
		double scale = piece.scale() * px;
		double wide = figure.wide * Motion.clamp(up * 2.2) * (1 + 0.14 * (1 - up)) * scale;
		// Items hover a little, so they don't look like they fell over.
		double hop = piece.part.kind == StoryPart.Kind.ITEM
			? (14 + Math.sin(age * 5 + piece.across) * 5) * px * Motion.clamp(up) : 0;
		painter.stretched(g, x, y, Math.max(9 * px, piece.shape.reach * scale * 0.8), 7 * px, 0, SHADOW_RGB,
			0.5 * Motion.clamp(up), false);
		AffineTransform saved = g.getTransform();
		g.translate(x, y - hop);
		g.rotate(Math.sin(age * 1.6 + piece.across) * 0.012);
		figure.picture.draw(g, -wide / 2, -figure.foot * up * scale, wide, figure.high * up * scale);
		g.setTransform(saved);
	}
}
