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
import com.immersivequesting.kit.paint.Fades;
import com.immersivequesting.kit.paint.HdPainter;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** A letter that lifts off the page in golden light, or pours down into you. */
final class LetterLight extends Light
{
	/** The letters there are. */
	private static final String LETTER_SIGNS = "ABDEGHKMNRSTWQaedghknrsy";
	/** How tall the kept shapes are. They're drawn smaller. */
	private static final float SHAPE_SIZE = 100;
	/** The shape of every letter, with its middle at 0. */
	private static final Shape[] LETTER_SHAPES = shapes();
	/** The share of its life by which it's fully there. */
	static final double FADE_IN_BY = 0.15;
	/** The share of its life from which it fades. */
	static final double FADE_OUT_FROM = 0.55;
	/** How big its glow is, next to the letter. */
	static final double GLOW_SIZE = 1.1;
	/** How strong that glow is. */
	static final double GLOW_STRENGTH = 0.35;
	/** How far its shadow is moved, in pixels. */
	static final double SHADOW_PIXELS = 0.8;
	/** How dark the shadow is. */
	static final double SHADOW_SHADE = 0.35;
	/** How strong the shadow is. */
	static final double SHADOW_STRENGTH = 0.8;
	/** How white the letter is. */
	static final double LETTER_WHITE = 0.35;
	/** How much the air slows it. */
	static final double AIR_DRAG = 0.3;
	/** How far it swings on its way into you. */
	static final double SWING_REACH = 40;
	/** How far round it swings on its way into you, in radians. */
	static final double SWING_TURN = 5;

	/** Which letter it is. */
	private final Shape shape;
	/** How tall it is. */
	private final double size;
	/** How far it's turned at first. */
	private final double startTurn;
	/** How fast it turns. */
	private final double turnRate;
	/** Its colour. */
	private final int rgb;
	/** Where it starts. */
	private final Vec from;
	/** What it pours into, or null if it drifts up. */
	private final You target;
	/** How high it ends when it pours into you. */
	private final double targetHeight;
	/** How fast its way bends, or where in its swing it starts. */
	private final double bend;
	/** How far east it is. */
	private double x;
	/** How far north it is. */
	private double y;
	/** How high it is. */
	private double z;
	/** How fast it moves. */
	private double speedX;
	/** How fast it moves. */
	private double speedY;
	/** How fast it moves. */
	private double speedZ;

	/** Sets up a letter. */
	private LetterLight(HdBits bits, Vec from, Vec speed, You target, double targetHeight, double bend, double life,
		double size, double startTurn, double turnRate, int rgb)
	{
		super(life);
		shape = LETTER_SHAPES[Math.min(LETTER_SHAPES.length - 1, (int) bits.between(0, LETTER_SHAPES.length))];
		this.from = Checks.notNull(from, "from");
		this.target = target;
		this.targetHeight = targetHeight;
		this.bend = bend;
		this.size = size;
		this.startTurn = startTurn;
		this.turnRate = turnRate;
		this.rgb = rgb;
		x = from.x;
		y = from.y;
		z = from.z;
		speedX = speed.x;
		speedY = speed.y;
		speedZ = speed.z;
	}

	/** One that drifts up off the page. */
	static LetterLight rising(HdBits bits, Vec from, Vec speed, double size, int rgb)
	{
		return new LetterLight(bits, from, speed, null, 0, bits.between(-1.2, 1.2), bits.between(1.1, 1.9), size,
			bits.between(-0.4, 0.4), bits.between(-0.7, 0.7), rgb);
	}

	/** One that pours into you. */
	static LetterLight pouring(HdBits bits, Vec from, You target, double height, double size, int rgb)
	{
		return new LetterLight(bits, from, new Vec(0, 0, 0), target, height, bits.anyAngle(), bits.between(0.7, 0.95),
			size, 0, bits.between(-2, 2), rgb);
	}

	/** Makes the shape of every letter once. */
	private static Shape[] shapes()
	{
		Font font = new Font(Font.SERIF, Font.BOLD, 1).deriveFont(SHAPE_SIZE);
		FontRenderContext plain = new FontRenderContext(null, true, true);
		Shape[] shapes = new Shape[LETTER_SIGNS.length()];
		for (int i = 0; i < shapes.length; i++)
		{
			Shape outline = font.createGlyphVector(plain, LETTER_SIGNS.substring(i, i + 1)).getOutline();
			Rectangle2D box = outline.getBounds2D();
			shapes[i] = AffineTransform.getTranslateInstance(-box.getCenterX(), -box.getCenterY())
				.createTransformedShape(outline);
		}
		return shapes;
	}

	/** Drifts up, or swings down into you. */
	@Override
	void move(double dt)
	{
		if (target != null)
		{
			double u = easeIn(progress());
			double swing = Math.sin(u * Math.PI) * SWING_REACH;
			x = Motion.lerp(from.x, target.getX(), u) + Math.cos(bend + u * SWING_TURN) * swing;
			y = Motion.lerp(from.y, target.getY(), u) + Math.sin(bend + u * SWING_TURN) * swing;
			z = Motion.lerp(from.z, targetHeight, u);
			return;
		}
		double kept = Math.exp(-AIR_DRAG * dt);
		double cos = Math.cos(bend * dt);
		double sin = Math.sin(bend * dt);
		double east = speedX * cos - speedY * sin;
		speedY = (speedX * sin + speedY * cos) * kept;
		speedX = east * kept;
		speedZ *= kept;
		x += speedX * dt;
		y += speedY * dt;
		z += speedZ * dt;
	}

	/** Draws the glow and the letter. */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D at = painter.project(x, y, z);
		if (at == null)
		{
			return;
		}
		double strength = Fades.fade(progress(), FADE_IN_BY, FADE_OUT_FROM);
		double tall = size * painter.scaleAt(x, y, z, at.getX(), at.getY());
		painter.soft(g, at.getX(), at.getY(), tall * GLOW_SIZE, rgb, strength * GLOW_STRENGTH);
		AffineTransform place = AffineTransform.getTranslateInstance(at.getX(), at.getY());
		place.rotate(startTurn + age() * turnRate);
		place.scale(tall / SHAPE_SIZE, tall / SHAPE_SIZE);
		Shape letter = place.createTransformedShape(shape);
		g.setColor(Colours.colour(Colours.shade(rgb, SHADOW_SHADE), strength * SHADOW_STRENGTH));
		g.fill(AffineTransform.getTranslateInstance(SHADOW_PIXELS, SHADOW_PIXELS).createTransformedShape(letter));
		g.setColor(Colours.colour(HdBits.paler(rgb, LETTER_WHITE), strength));
		g.fill(letter);
	}
}
