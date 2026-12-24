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
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/** A picture kept at a few sizes, so it stays smooth when it's drawn small. */
final class Picture
{
	/** How many sizes are kept. Each is half the one before. */
	static final int LEVEL_COUNT = 3;

	/** The picture at each size, biggest first. */
	private final BufferedImage[] levels = new BufferedImage[LEVEL_COUNT];

	/** Makes the smaller sizes. */
	Picture(BufferedImage full)
	{
		levels[0] = Checks.notNull(full, "full");
		for (int i = 1; i < LEVEL_COUNT; i++)
		{
			BufferedImage bigger = levels[i - 1];
			levels[i] = new BufferedImage(Math.max(1, (bigger.getWidth() + 1) / 2),
				Math.max(1, (bigger.getHeight() + 1) / 2), BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = levels[i].createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.drawImage(bigger, 0, 0, levels[i].getWidth(), levels[i].getHeight(), null);
			g.dispose();
		}
	}

	/** The biggest size. */
	BufferedImage full()
	{
		return levels[0];
	}

	/** Draws it at a spot and a size, in pixels. */
	void draw(Graphics2D g, double x, double y, double wide, double high)
	{
		if (!(wide > 0) || !(high > 0) || !Double.isFinite(x + y + wide + high))
		{
			return;
		}
		int level = 0;
		while (level < LEVEL_COUNT - 1 && levels[level + 1].getHeight() >= high && levels[level + 1].getWidth() >= wide)
		{
			level++;
		}
		BufferedImage image = levels[level];
		Object before = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(image, new AffineTransform(wide / image.getWidth(), 0, 0, high / image.getHeight(), x, y), null);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
			before == null ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : before);
	}
}
