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
import com.immersivequesting.kit.paint.HdPainter;
import com.immersivequesting.kit.particles.Particles;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Every light Questing draws itself in the HD look. */
final class Lights
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(Lights.class);
	/** The most lights at once, so a big ceremony can never slow the game down. */
	static final int MAX_LIGHTS = 400;

	/** The lights being drawn, oldest first. */
	private final List<Light> live = new ArrayList<>();

	/** Adds a light. */
	void add(Light light)
	{
		Checks.notNull(light, "light");
		if (live.size() < MAX_LIGHTS)
		{
			live.add(light);
		}
	}

	/** Moves every light on by one frame. */
	void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		each("move", light -> light.advance(step));
		live.removeIf(Light::isOver);
	}

	/** Draws what lies on the ground. */
	void drawGround(Graphics2D g, HdPainter painter)
	{
		each("draw", light -> light.drawGround(g, painter));
	}

	/** Draws what's in the air. */
	void drawAir(Graphics2D g, HdPainter painter)
	{
		each("draw", light -> light.drawAir(g, painter));
	}

	/** Does one thing with every light. A light that one of them adds on the way waits for the next frame. */
	private void each(String what, Consumer<Light> job)
	{
		List<Light> failed = null;
		int count = live.size();
		for (int i = 0; i < count; i++)
		{
			Light light = live.get(i);
			try
			{
				job.accept(light);
			}
			catch (RuntimeException e)
			{
				LOG.debug("Could not {} a {}, so it was removed", what, light.getClass().getSimpleName(), e);
				failed = failed == null ? new ArrayList<>() : failed;
				failed.add(light);
			}
		}
		if (failed != null)
		{
			live.removeAll(failed);
		}
	}

	/** The lights being drawn. */
	List<Light> getLive()
	{
		return Collections.unmodifiableList(live);
	}

	/** Removes every light. */
	void clear()
	{
		live.clear();
	}
}
