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
import com.immersivequesting.kit.core.GameUnits;
import com.immersivequesting.kit.core.Motion;
import com.immersivequesting.kit.particles.Particles;
import com.immersivequesting.kit.props.PropPath;
import com.immersivequesting.kit.props.PropPose;

/** A reward's way to you: out from under the pages, round to one side and into your hands. */
final class RewardPath implements PropPath
{
	/** How long it takes, in seconds. */
	static final double FLIGHT_SECONDS = 1.25;
	/** How high it starts: just under the book. */
	static final double START_HEIGHT = 286;
	/** How high it ends: at your hands. */
	static final double END_HEIGHT = 112;
	/** How far it swings out to the side. */
	static final double SWING_REACH = 104;
	/** How much of its way the swing out takes, turned over. */
	static final double SWING_SPEED = 1.15;
	/** How far it swings towards the camera. */
	static final double NEAR_REACH = 62;
	/** How far it arcs up. */
	static final double ARC_HEIGHT = 10;
	/** How long it takes to grow, in seconds. */
	static final double GROW_SECONDS = 0.25;
	/** How long it's a bit too big as it grows, in seconds. */
	static final double POP_SECONDS = 0.3;
	/** How much too big it gets. */
	static final double POP_EXTRA = 0.15;
	/** How long it shrinks at the end, in seconds. */
	static final double SHRINK_SECONDS = 0.22;
	/** How much it shrinks. */
	static final double SHRINK_SHARE = 0.75;
	/** How fast it turns, in the game's turning units a second. */
	static final double TURN_RATE = 4.4 * GameUnits.FULL_TURN / Particles.FULL_CIRCLE;

	/** Knows which way the camera looks. */
	private final HdBits bits;
	/** Where you are. */
	private final You you;
	/** Which side it swings to, and how far, from -1 to 1. */
	private final double side;

	/** Sets up the path. */
	RewardPath(HdBits bits, You you, double side)
	{
		this.bits = Checks.notNull(bits, "bits");
		this.you = Checks.notNull(you, "you");
		this.side = side;
	}

	/** Puts the reward where it is on its way. */
	@Override
	public void at(double age, PropPose pose)
	{
		double u = Motion.clamp(age / FLIGHT_SECONDS);
		double bow = Math.sin(u * Math.PI);
		double out = Math.sin(Math.min(1, u * SWING_SPEED) * Math.PI) * SWING_REACH * side;
		double up = Motion.lerp(START_HEIGHT, END_HEIGHT, Motion.smooth(u)) + bow * ARC_HEIGHT;
		Vec spot = bits.beside(you.getX(), you.getY(), up, out, -bow * NEAR_REACH);
		pose.x = spot.x;
		pose.y = spot.y;
		pose.z = spot.z;
		pose.orientation = age * TURN_RATE;
		double grown = Motion.smooth(age / GROW_SECONDS)
			+ POP_EXTRA * Math.sin(Motion.clamp(age / POP_SECONDS) * Math.PI);
		pose.size = grown * (1 - SHRINK_SHARE * Light.easeIn((age - FLIGHT_SECONDS + SHRINK_SECONDS) / SHRINK_SECONDS));
	}
}
