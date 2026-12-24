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

/** Something light that sways as it falls, lies on the ground for a moment and is gone. */
abstract class Drifter extends Light
{
	/** How it falls. */
	static final class Fall
	{
		/** How fast it's pulled down. */
		private final double gravity;
		/** How much the air slows it. */
		private final double drag;
		/** How fast it sways. */
		private final double swayRate;
		/** How far it sways. */
		private final double swayReach;

		/** Holds the numbers. */
		Fall(double gravity, double drag, double swayRate, double swayReach)
		{
			this.gravity = gravity;
			this.drag = Checks.notNegative(drag, "drag");
			this.swayRate = swayRate;
			this.swayReach = swayReach;
		}
	}

	/** How long it takes to fade away, in seconds. */
	static final double FADE_SECONDS = 0.5;

	/** How far east it is. */
	protected double x;
	/** How far north it is. */
	protected double y;
	/** How high it is. */
	protected double z;
	/** Which way it sways, and where in its sway it starts. */
	protected final double startAngle;
	/** How fast it moves. */
	private double speedX;
	/** How fast it moves. */
	private double speedY;
	/** How fast it moves. */
	private double speedZ;
	/** How it falls. */
	private final Fall fall;
	/** How long it lies on the ground, in seconds. */
	private final double restSeconds;
	/** When it landed, or below 0. */
	private double landedAt = -1;

	/** Lets go of it. */
	Drifter(double life, Vec from, Vec speed, Fall fall, double startAngle, double restSeconds)
	{
		super(life);
		x = from.x;
		y = from.y;
		z = from.z;
		speedX = speed.x;
		speedY = speed.y;
		speedZ = speed.z;
		this.fall = Checks.notNull(fall, "fall");
		this.startAngle = startAngle;
		this.restSeconds = restSeconds;
	}

	/** Drifts down until it lands. */
	@Override
	final void move(double dt)
	{
		if (hasLanded())
		{
			return;
		}
		double kept = Math.exp(-fall.drag * dt);
		speedX *= kept;
		speedY *= kept;
		speedZ = (speedZ - fall.gravity * dt) * kept;
		double sway = Math.cos(age() * fall.swayRate + startAngle) * fall.swayReach;
		x += (speedX + Math.cos(startAngle) * sway) * dt;
		y += (speedY + Math.sin(startAngle) * sway) * dt;
		z += speedZ * dt;
		if (z <= 0)
		{
			z = 0;
			landedAt = age();
		}
	}

	/** Whether it lies on the ground. */
	final boolean hasLanded()
	{
		return landedAt >= 0;
	}

	/** How long it has been in the air, in seconds. */
	final double airSeconds()
	{
		return hasLanded() ? landedAt : age();
	}

	/** How much of it is left as it fades away, from 1 to 0. */
	final double fading()
	{
		return Motion.clamp(left() / FADE_SECONDS);
	}

	/** How long it has left, in seconds. */
	private double left()
	{
		double left = life() - age();
		return hasLanded() ? Math.min(left, landedAt + restSeconds - age()) : left;
	}

	/** Over once it's gone. */
	@Override
	boolean isOver()
	{
		return left() <= 0;
	}
}
