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
import com.immersivequesting.kit.hd.HdKind;
import com.immersivequesting.kit.paint.Colours;
import com.immersivequesting.kit.paint.Ramp;
import java.util.function.ObjIntConsumer;

/** What every storybook throws about: sparks, scraps of paper and loose pages. */
final class PageBits
{
	/** The turn that spreads pieces evenly over a ball, in radians. */
	static final double GOLDEN_TURN = 2.39996;
	/** The colours of loose pages. */
	private static final int[] PAGE_COLOURS =
	{
		0xF6EBCF, 0xEFE0BA, 0xFBF4E0
	};
	/** The cream of plain scraps. */
	static final int CREAM_RGB = 0xF6EBCF;

	/** The building blocks. */
	private final HdBits bits;

	/** Joins the parts together. */
	PageBits(HdBits bits)
	{
		this.bits = Checks.notNull(bits, "bits");
	}

	/** A speed to the right, away from the camera and up. */
	Vec push(double right, double deep, double up)
	{
		return bits.beside(0, 0, up, right, deep);
	}

	/** Sends pieces out in every direction, evenly over a ball. */
	void ball(double count, double speed, double up, ObjIntConsumer<Vec> action)
	{
		long many = Math.round(count);
		for (int i = 0; i < many; i++)
		{
			double tilt = 1 - 2 * (i + 0.5) / many;
			double flat = Math.sqrt(1 - tilt * tilt);
			double angle = i * GOLDEN_TURN + bits.between(-0.2, 0.2);
			double fast = speed * bits.between(0.75, 1.1);
			action.accept(new Vec(Math.cos(angle) * flat * fast, Math.sin(angle) * flat * fast, tilt * fast + up), i);
		}
	}

	/** A spark that cools as it flies. */
	void spark(Vec from, Vec speed, int rgb)
	{
		bits.add(HdKind.SPARK, from, speed, bits.between(0.6, 1.1), 1.8, rgb).air(330, 0.8).bounceOnce(0.5)
			.look(look -> look.ramp = new Ramp(Colours.WHITE_RGB).then(0.3, HdBits.paler(rgb, 0.4)).then(0.65, rgb)
				.then(1, Colours.shade(rgb, 0.45)));
	}

	/** A scrap of paper: gold, cream or a little of the book's own colour. */
	void scrap(Vec from, Vec speed, int rgb, int coverRgb)
	{
		int colour = bits.pick(rgb, rgb, CREAM_RGB, CREAM_RGB, HdBits.paler(coverRgb, 0.15));
		bits.light(new PaperLight(false, from, speed, flutter(2.1), bits.between(2, 2.9), bits.between(2.8, 4.4),
			bits.anyAngle(), bits.between(-2, 2), bits.between(5, 10), colour));
	}

	/** A page that came loose. */
	void loosePage(Vec from, Vec speed, double life)
	{
		bits.light(new PaperLight(true, from, speed, flutter(2.3), bits.between(life - 0.4, life + 0.3),
			bits.between(8.5, 11.5), bits.anyAngle(), bits.between(-2, 2), bits.between(1.6, 3),
			bits.pick(PAGE_COLOURS)));
	}

	/** How paper falls. */
	private Drifter.Fall flutter(double drag)
	{
		return new Drifter.Fall(150, drag, bits.between(2, 3.2), bits.between(30, 55));
	}
}
