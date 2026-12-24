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

/** One piece of the HD look that Questing draws itself, such as the book, a loose page or a letter. */
abstract class Light
{
	/** How long it lasts, in seconds. */
	private final double life;
	/** How long it has been around, in seconds. */
	private double age;
	/** What is left of the next thing it throws off, as a share. */
	private double owed;

	/** Sets up a light. */
	Light(double life)
	{
		this.life = Checks.above(life, 0, "life");
	}

	/** Moves the light on by one frame. */
	final void advance(double dt)
	{
		age += dt;
		move(dt);
	}

	/** Puts the light where it belongs now. */
	void move(double dt)
	{
	}

	/** Draws the part that lies on the ground. */
	void drawGround(Graphics2D g, HdPainter painter)
	{
	}

	/** Draws the part that's in the air. */
	void drawAir(Graphics2D g, HdPainter painter)
	{
	}

	/** Whether the light's time is up. */
	boolean isOver()
	{
		return age >= life;
	}

	/** How long the light has been around. */
	final double age()
	{
		return age;
	}

	/** How long the light lasts. */
	final double life()
	{
		return life;
	}

	/** How far through its life the light is. */
	final double progress()
	{
		return Motion.clamp(age / life);
	}

	/** How many things it throws off this frame, at this many a second. */
	final int due(double rate, double dt)
	{
		owed += rate * dt;
		int count = (int) owed;
		owed -= count;
		return count;
	}

	/** A curve that starts slowly and speeds up. */
	static double easeIn(double progress)
	{
		double u = Motion.clamp(progress);
		return u * u;
	}
}
