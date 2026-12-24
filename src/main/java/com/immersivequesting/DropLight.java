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

import com.immersivequesting.kit.paint.HdPainter;
import java.awt.Graphics2D;

/** A drop of water. */
final class DropLight extends TrailedLight
{
	/** How big it's drawn, next to its size. */
	static final double DOT_SHARE = 0.6;
	/** How solid it is. */
	static final double DOT_STRENGTH = 0.95;

	/** How big it is. */
	private final double size;
	/** How fast it goes. */
	private final Vec speed;
	/** Where it starts. */
	private final Vec from;
	/** How fast it's pulled down. */
	private final double gravity;

	/** Throws a drop. */
	DropLight(Vec from, Vec speed, double gravity, double life, double size, int rgb)
	{
		super(life, rgb, new Style(0, 1.1, 4, 0.85, 0.01, 0.8));
		this.from = from;
		this.speed = speed;
		this.gravity = gravity;
		this.size = size;
	}

	/** Flies on. */
	@Override
	void place(double dt)
	{
		x = from.x + speed.x * age();
		y = from.y + speed.y * age();
		z = Math.max(0, from.z + speed.z * age() - gravity * age() * age() / 2);
	}

	/** Draws the streak and the drop. */
	@Override
	void drawAt(Graphics2D g, HdPainter painter, double atX, double atY, double scale, double strength)
	{
		super.drawAt(g, painter, atX, atY, scale, strength);
		painter.dot(g, atX, atY, size * scale * DOT_SHARE, rgb, strength * DOT_STRENGTH);
	}
}
