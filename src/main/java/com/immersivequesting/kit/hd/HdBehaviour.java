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
package com.immersivequesting.kit.hd;

import com.immersivequesting.kit.paint.Fades;
import com.immersivequesting.kit.particles.Particle;

/**
 * WHAT: What each HD kind does of its own accord each frame, before the engine moves it.
 * FUNCTION: run() looks at the kind and, for the ones that need it, flickers embers and flames, curls and wobbles
 * smoke, curls motes, and sets the speed of fireflies, which follow their own path.
 * WHY: Kept in one place so HdEffects stays readable.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
final class HdBehaviour
{
	/** How fast an ember drifts along x, in radians per second of its wobble. */
	static final double EMBER_DRIFT_X = 2.3;
	/** How fast an ember drifts along y, in radians per second of its wobble. */
	static final double EMBER_DRIFT_Y = 1.9;
	/** How hard an ember drifts, in local units per second squared. */
	static final double EMBER_DRIFT_FORCE = 40;
	/** How fast a puff wobbles, in radians per second. */
	static final double PUFF_WOBBLE_RATE = 1.4;
	/** How fast a flame flickers from side to side, in radians per second. */
	static final double FLAME_FLICKER_RATE = 13;
	/** How hard a flame flickers, in local units per second squared. */
	static final double FLAME_FLICKER_FORCE = 110;
	/** How hard a firefly's turning changes at random, in radians per second squared either way. */
	static final double FIREFLY_JITTER = 4;
	/** How fast a firefly's turning dies away, per second. */
	static final double FIREFLY_TURN_DAMPING = 1.5;
	/** How hard a firefly that has strayed turns back toward home, per radian it's off. */
	static final double FIREFLY_HOMING = 1.6;
	/** The fastest a firefly turns, in radians per second. */
	static final double FIREFLY_MAX_TURN = 1.6;
	/** How fast a firefly calms down, per second. */
	static final double FIREFLY_CALMING = 0.8;
	/** How much faster an excited firefly flies, as a share of its speed. */
	static final double FIREFLY_EXCITED_SPEED = 1.6;
	/** How fast a firefly bobs up and down, in radians per second. */
	static final double FIREFLY_BOB_RATE = 1.3;
	/** How fast a firefly bobs, in local units per second. */
	static final double FIREFLY_BOB_SPEED = 16;
	/** How hard a firefly is drawn back to its favourite height, per local unit it's off. */
	static final double FIREFLY_HEIGHT_PULL = 0.8;
	/** The lowest a firefly flies, in local units. */
	static final double FIREFLY_LOWEST = 15;
	/** The shortest a firefly's light stays on, in seconds. */
	static final double FIREFLY_ON_LOW = 0.6;
	/** The longest a firefly's light stays on, in seconds. */
	static final double FIREFLY_ON_HIGH = 1.2;
	/** The shortest a firefly stays dark, in seconds. */
	static final double FIREFLY_OFF_LOW = 0.8;
	/** The longest a firefly stays dark, in seconds. */
	static final double FIREFLY_OFF_HIGH = 2.6;

	/** The engine whose particles these are. */
	private final HdEffects effects;

	/**
	 * WHAT: The behaviour for one HD engine.
	 * FUNCTION: Keeps the engine.
	 * WHY: The behaviours take their random numbers from it.
	 * PRE: effects is not null.
	 * POST: Ready.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	HdBehaviour(HdEffects effects)
	{
		this.effects = effects;
	}

	/**
	 * WHAT: Runs one particle's own behaviour for a frame.
	 * FUNCTION: Picks it by kind; kinds with nothing of their own to do are left alone.
	 * WHY: HdEffects.update() calls it for each particle alive at the start of the frame.
	 * PRE: Client thread. step is above 0 and at most Particles.MAX_STEP.
	 * POST: p's speed or look may have changed; new particles may have been added.
	 * RETURN: Nothing.
	 * THROWS: Nothing of its own.
	 */
	void run(Particle<HdKind> p, double step)
	{
		switch (p.kind)
		{
			case EMBER:
				p.vx += Math.sin(p.age * EMBER_DRIFT_X + p.phase) * EMBER_DRIFT_FORCE * step;
				p.vy += Math.cos(p.age * EMBER_DRIFT_Y + p.phase) * EMBER_DRIFT_FORCE * step;
				break;
			case SMOKE:
				puff(p, step);
				break;
			case FLAME:
				p.vx += Math.sin(p.age * FLAME_FLICKER_RATE + p.phase) * FLAME_FLICKER_FORCE * step;
				break;
			case MOTE:
				curl(p, step);
				break;
			case FIREFLY:
				firefly(p, step);
				break;
			default:
				break;
		}
	}

	/**
	 * WHAT: A puff's drift: curl and wobble.
	 * FUNCTION: Curls its path and wobbles it from side to side.
	 * WHY: Smoke rolls and sways as it rises.
	 * PRE: p is a puff kind.
	 * POST: p's speed has changed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void puff(Particle<HdKind> p, double step)
	{
		HdLook look = HdEffects.look(p);
		curl(p, step);
		if (look.wobble != 0)
		{
			p.vx += Math.sin(p.age * PUFF_WOBBLE_RATE + p.phase) * look.wobble * step;
		}
	}

	/**
	 * WHAT: Turns a particle's path across the ground by its curl.
	 * FUNCTION: Rotates its sideways speed by curl times step radians.
	 * WHY: Smoke and motes curl rather than fly straight.
	 * PRE: None.
	 * POST: p's sideways speed has turned.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void curl(Particle<HdKind> p, double step)
	{
		double curl = HdEffects.look(p).curl;
		if (curl == 0)
		{
			return;
		}
		double turn = curl * step;
		double cos = Math.cos(turn);
		double sin = Math.sin(turn);
		double vx = p.vx * cos - p.vy * sin;
		p.vy = p.vx * sin + p.vy * cos;
		p.vx = vx;
	}

	/**
	 * WHAT: A firefly's wandering and blinking.
	 * FUNCTION: Its turning drifts at random and dies away; if it strays past its reach it turns back toward home.
	 * It flies on its heading (faster while excited), bobs, and is drawn back to its favourite height, never below
	 * FIREFLY_LOWEST; its speed is set so the engine lands it there. Its light blinks on for a while (a quick
	 * flash, then a slow fade) and stays dark for a while, picked afresh each blink.
	 * WHY: Fireflies wander in lazy curves and flash out of step with each other.
	 * PRE: p is a firefly; step above 0.
	 * POST: p's speed and look have moved on.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void firefly(Particle<HdKind> p, double step)
	{
		HdLook look = HdEffects.look(p);
		look.turnRate += effects.between(-1, 1) * FIREFLY_JITTER * step;
		look.turnRate *= Math.exp(-FIREFLY_TURN_DAMPING * step);
		double toX = look.centreX - p.x;
		double toY = look.centreY - p.y;
		if (Math.hypot(toX, toY) > look.reach)
		{
			double off = Math.atan2(toY, toX) - look.heading;
			off = Math.atan2(Math.sin(off), Math.cos(off));
			look.turnRate += off * FIREFLY_HOMING * step;
		}
		look.turnRate = Math.max(-FIREFLY_MAX_TURN, Math.min(FIREFLY_MAX_TURN, look.turnRate));
		look.heading += look.turnRate * step;
		look.excite = Math.max(0, look.excite - step * FIREFLY_CALMING);
		double speed = look.speed * (1 + FIREFLY_EXCITED_SPEED * look.excite);
		p.vx = Math.cos(look.heading) * speed;
		p.vy = Math.sin(look.heading) * speed;
		double rise = Math.sin(p.age * FIREFLY_BOB_RATE + p.phase) * FIREFLY_BOB_SPEED
			+ (look.centreZ - p.z) * FIREFLY_HEIGHT_PULL;
		double nextZ = Math.max(FIREFLY_LOWEST, p.z + rise * step);
		p.vz = (nextZ - p.z) / step;
		look.blink += step;
		if (look.blink > look.lightOn + look.lightOff)
		{
			look.blink = 0;
			look.lightOn = effects.between(FIREFLY_ON_LOW, FIREFLY_ON_HIGH);
			look.lightOff = effects.between(FIREFLY_OFF_LOW, FIREFLY_OFF_HIGH);
		}
		double lit = look.blink < look.lightOn ? Fades.flash(look.blink / look.lightOn) : 0;
		look.bright = Math.max(lit, look.excite);
	}
}
