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
import com.immersivequesting.kit.paint.HdPainter;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The storybook. It opens above you, its story stands up, and at the end it shuts and drops into you. */
final class BookLight extends Light
{
	/** When it opens, in seconds. */
	static final double OPENS_AT = 0.42;
	/** How long a page takes to turn, in seconds. */
	static final double TURN_SECONDS = 0.42;
	/** How long before its end it's shut, in seconds. */
	static final double SHUT_SECONDS = 0.42;
	/** How far to either side its size on the screen is measured. */
	static final double MEASURE_REACH = 200;
	/** How long before a piece stands up its falling star sets off, in seconds. */
	static final double STAR_SECONDS = 0.42;
	/** How long after the pages open late pieces stand up, in seconds. */
	static final double LATE_SECONDS = 0.05;

	/** One model and when it's up. */
	static final class Standing
	{
		/** The model. */
		final StoryPiece piece;
		/** When it stands up, in seconds. */
		private final double start;
		/** When it lies down, in seconds. */
		private final double end;
		/** Whether its star has set off. */
		private boolean announced;

		/** Holds the facts. */
		private Standing(StoryPiece piece, double start, double end)
		{
			this.piece = piece;
			this.start = start;
			this.end = end;
		}
	}

	/** One story and when its models are up. */
	private static final class Act
	{
		/** The models. */
		private final Cast cast;
		/** When the first stands up, in seconds. */
		private final double from;
		/** How long after one the next stands up, in seconds. */
		private final double gap;
		/** When they lie down, in seconds. */
		private final double end;

		/** Holds the facts. */
		private Act(Cast cast, double from, double gap, double end)
		{
			this.cast = cast;
			this.from = from;
			this.gap = gap;
			this.end = end;
		}
	}

	/** The building blocks. */
	private final HdBits bits;
	/** Where you are. */
	private final You you;
	/** Which way the camera looks. */
	private final Camera camera;
	/** How big it is. */
	private final double size;
	/** How high it floats. */
	private final double height;
	/** The colour of its light. */
	private final int rgb;
	/** The colour of its cover. */
	private final int coverRgb;
	/** When its pages turn, in seconds. */
	private double[] turns = new double[0];
	/** How many letters rise from it every second. */
	private double letterRate;
	/** Stories whose models aren't ready yet. */
	private final List<Act> waiting = new ArrayList<>();
	/** The models on its pages, the furthest first. */
	private final List<Standing> standing = new ArrayList<>();
	/** Told about every model just before it stands up. */
	private Consumer<Standing> announcer = piece ->
	{
	};
	/** How far open it is, from 0 to 1. */
	private double open;
	/** How big it is now. */
	private double nowSize = 0.01;
	/** How high its middle is now. */
	private double nowHeight;

	/** Sets up a shut book. */
	BookLight(HdBits bits, You you, Camera camera, double life, double size, double height, int rgb, int coverRgb)
	{
		super(life);
		this.bits = Checks.notNull(bits, "bits");
		this.you = Checks.notNull(you, "you");
		this.camera = Checks.notNull(camera, "camera");
		this.size = Checks.above(size, 0, "size");
		this.height = height;
		this.rgb = rgb;
		this.coverRgb = coverRgb;
		nowHeight = camera.above(height);
	}

	/** Lets some pages turn, one after another. */
	void turnPages(int count, double gap)
	{
		turns = new double[count];
		for (int i = 0; i < count; i++)
		{
			turns[i] = OPENS_AT + 0.2 + i * gap;
		}
	}

	/** Lets this many letters rise from the pages every second. */
	void letters(double rate)
	{
		letterRate = rate;
	}

	/** Lets a story stand up. */
	void show(Cast cast, double from, double gap, double end)
	{
		waiting.add(new Act(Checks.notNull(cast, "cast"), from, gap, end));
	}

	/** Tells someone about every model just before it stands up. */
	void announce(Consumer<Standing> listener)
	{
		announcer = Checks.notNull(listener, "listener");
	}

	/** Where a spot of the book is in the world: across, up the page and off the page. */
	Vec spot(double across, double up, double off)
	{
		double cos = Math.cos(camera.tilt());
		double sin = Math.sin(camera.tilt());
		return bits.beside(you.getX(), you.getY(), nowHeight + nowSize * (up * sin + off * cos), nowSize * across,
			nowSize * (up * cos - off * sin));
	}

	/** How far something has sprung up: 0 is not at all, and it goes a bit past 1 on the way. */
	static double sprung(double share)
	{
		double v = Motion.clamp(share) - 1;
		return share <= 0 ? 0 : 1 + 2.4 * v * v * v + 1.4 * v * v;
	}

	/** Opens, floats and shuts. */
	@Override
	void move(double dt)
	{
		double left = life() - age();
		double top = camera.above(height);
		double come = Motion.clamp(age() / 0.38);
		open = Motion.smooth((age() - OPENS_AT) / 0.5) * (1 - Motion.smooth((SHUT_SECONDS + 0.42 - left) / 0.42));
		nowSize = size * (sprung(come) * 0.98 + 0.02) * (1 - 0.92 * easeIn((SHUT_SECONDS - 0.08 - left) / 0.32));
		nowHeight = top + Math.sin(age() * 1.7) * 3 * open + 60 * (1 - Motion.easeOut(come))
			- (top - 120) * easeIn((SHUT_SECONDS - left) / 0.42);
		waiting.removeIf(this::place);
		for (Standing one : standing)
		{
			if (!one.announced && age() >= one.start - STAR_SECONDS)
			{
				one.announced = true;
				announcer.accept(one);
			}
		}
		boolean rising = open > 0.6 && left > 1.9;
		for (int i = due(rising ? letterRate : 0, dt); i > 0; i--)
		{
			letter();
		}
	}

	/** Lets one letter rise from the pages. */
	private void letter()
	{
		Vec at = spot((bits.chance(0.5) ? 1 : -1) * bits.between(50, 72), bits.between(-44, 40), 3);
		Vec speed = new Vec((at.x - you.getX()) * bits.between(0.1, 0.6), (at.y - you.getY()) * bits.between(0.1, 0.6),
			bits.between(30, 62));
		bits.light(LetterLight.rising(bits, at, speed, bits.between(7, 11) * Math.sqrt(size),
			HdBits.paler(rgb, bits.between(0, 0.45))));
	}

	/** Gives a story's models their times once they're ready, and says whether that's done. */
	private boolean place(Act act)
	{
		if (!act.cast.isLaid())
		{
			return false;
		}
		List<StoryPiece> pieces = new ArrayList<>(act.cast.getPieces());
		pieces.sort((a, b) -> Double.compare(b.up, a.up));
		double from = Math.max(act.from, age() + LATE_SECONDS);
		for (int i = 0; i < pieces.size(); i++)
		{
			standing.add(new Standing(pieces.get(i), from + i * act.gap, act.end - (pieces.size() - i) * 0.03));
		}
		standing.sort((a, b) -> Double.compare(b.piece.up, a.piece.up));
		return true;
	}

	/** Draws the book and everything on it. */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		// The game rounds every spot to whole pixels, so the book is measured where it hangs still, then moved.
		double top = camera.above(height);
		Vec leftSpot = bits.beside(you.getX(), you.getY(), top, -MEASURE_REACH, 0);
		Vec rightSpot = bits.beside(you.getX(), you.getY(), top, MEASURE_REACH, 0);
		Point2D left = painter.project(leftSpot.x, leftSpot.y, leftSpot.z);
		Point2D right = painter.project(rightSpot.x, rightSpot.y, rightSpot.z);
		if (left == null || right == null)
		{
			return;
		}
		double unit = left.distance(right) / (2 * MEASURE_REACH);
		double x = (left.getX() + right.getX()) / 2;
		double y = (left.getY() + right.getY()) / 2 - (nowHeight - top) * unit * camera.upShare();
		if (!(unit > 0) || !Double.isFinite(x + y + unit))
		{
			return;
		}
		double[] turning = new double[turns.length];
		for (int i = 0; i < turns.length; i++)
		{
			turning[i] = Motion.clamp((age() - turns[i]) / TURN_SECONDS);
		}
		BookPainter book = new BookPainter(g, painter, x, y, unit * nowSize, open, rgb, coverRgb);
		book.book(turning);
		for (Standing one : standing)
		{
			double up = sprung((age() - one.start) / 0.45) * (1 - Motion.smooth((age() - one.end) / 0.28));
			if (up > 0.02)
			{
				book.piece(one.piece, up, age());
			}
		}
		book.burst(1 - (age() - OPENS_AT - 0.35) / 0.5);
	}
}
