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

import com.immersivequesting.kit.paint.Ramp;

/**
 * WHAT: The extra look of one HD particle: the few settings its kind reads beyond the particle's own fields.
 * FUNCTION: Plain public fields, grouped by the kinds that use them; each kind reads only its own. HdEffects makes
 * one for every particle it adds and keeps it in the particle's extra field, so it stays with the particle for its
 * whole life. Fields a kind doesn't use stay at their defaults.
 * WHY: A spark needs a colour ramp, a puff of smoke how big it grows and how it fades. One small holder keeps them
 * together without adding dozens of fields to every particle.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Not applicable.
 */
public final class HdLook
{
	/** How strong it's drawn, 0 to 1 (flashes, puffs, rings, glints). */
	public double alpha = 1;
	/** The colours it passes through as it ages, or null for its plain colour (sparks, smoke). */
	public Ramp ramp;
	/** How far along its ramp it starts, 0 to 1. */
	public double rampStart;
	/** Its trail's thickness, in pixels at a scale of 1 (sparks, rings). */
	public double line;
	/** How far back its trail reaches, in seconds of travel. */
	public double tail;

	/** Its radius when it starts, in local units (puffs, rings, flames). */
	public double startRadius;
	/** Its radius when it ends, in local units (puffs, rings). */
	public double endRadius;
	/** How much of its life it takes to fade in (puffs). */
	public double fadeIn = HdEffects.DEFAULT_FADE_IN;
	/** Where in its life it starts to fade out (puffs). */
	public double fadeOutFrom = HdEffects.DEFAULT_FADE_OUT_FROM;
	/** How much the lit top of a puff is mixed toward white. */
	public double shine = HdEffects.DEFAULT_SHINE;
	/** Whether a puff gets a lit top. */
	public boolean litTop = true;
	/** How hard it wobbles from side to side, in local units per second squared (smoke). */
	public double wobble;
	/** How fast its path curls round, in radians per second (smoke, motes). */
	public double curl;
	/** How fast an ember flickers, in radians per second. */
	public double flicker;

	/** The radius of its shadow on the ground, in local units; 0 for none (leaves, petals, feathers). */
	public double shadow;
	/** How dark its shadow is, 0 to 1. */
	public double shadowAlpha = HdEffects.DEFAULT_SHADOW_ALPHA;

	/** The x of the spot a firefly roams round. */
	public double centreX;
	/** The y of the spot a firefly roams round. */
	public double centreY;
	/** The height a firefly likes to fly at. */
	public double centreZ;
	/** Which way a firefly is heading, in radians. */
	public double heading;
	/** How far from there a firefly roams, in local units. */
	public double reach;
	/** How fast a firefly turns, in radians per second. */
	public double turnRate;
	/** How fast a firefly flies, in local units per second. */
	public double speed;

	/** How excited a firefly is, 0 to 1: it flies faster and glows while it lasts. */
	public double excite;
	/** How far through its blink a firefly is, in seconds. */
	public double blink;
	/** How long a firefly's light stays on in this blink, in seconds. */
	public double lightOn;
	/** How long a firefly stays dark after this blink, in seconds. */
	public double lightOff;
	/** How bright a firefly is now, 0 to 1. */
	public double bright;
}
