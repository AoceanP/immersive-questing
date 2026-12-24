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
package com.immersivequesting.kit.props;

import com.immersivequesting.kit.core.Checks;
import com.immersivequesting.kit.core.GameUnits;
import net.runelite.api.Model;
import net.runelite.api.RuneLiteObject;

/**
 * WHAT: One prop, a real 3D game model in the world, and everything about how it moves.
 * FUNCTION: Props.launch() makes one and sets its flight. The effect may then set the public fields (its spin and when
 * it goes) and call resize(). After that Props.update() reads it every frame.
 * WHY: An effect sets everything up once, when it launches the prop, and then the prop runs by itself.
 * PRE: Client thread. Spots are in local units, heights are above the ground and times are in seconds.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class Prop
{
	/** The item of a prop that never changes size. */
	static final int NO_ITEM = -1;
	/** The step shown before any has been, so the first one is always set. */
	static final int NOTHING_SHOWN = -1;

	/** The game's own object that is drawn in the world. */
	public final RuneLiteObject object;
	/** The floor it's on, 0 to 3. */
	public final int plane;
	/** The worldview it lives in: the main world, or a boat's deck so it sails with you. */
	public final int view;
	/** What it belongs to. */
	public PropGroup group;
	/** When it goes, in seconds; it stays until it's cleared if this is never set. */
	public double expires = Double.MAX_VALUE;
	/** How fast it turns, in game turn units per second (GameUnits.FULL_TURN is all the way round). */
	public double spinPerSecond;
	/** Seconds for the spin to wind down; 0 spins at the same speed until it goes. */
	public double spinSettle;

	/** Where the flight began, east to west. */
	double fromX;
	/** Where the flight began, south to north. */
	double fromY;
	/** The height the flight began at. */
	double fromZ;
	/** Where the flight ends, east to west. */
	double toX;
	/** Where the flight ends, south to north. */
	double toY;
	/** The height the flight ends at. */
	double toZ;
	/** How high the flight arcs above a straight line. */
	double peak;
	/** When the flight starts, in seconds. */
	double start;
	/** How long the flight takes, in seconds. */
	double duration;
	/** Whether it does a small hop as it lands; false once it has landed. */
	boolean bounce;
	/** The way it faces before any spin, in game turn units. */
	double baseOrientation;
	/** The item it shows, for resizing, or NO_ITEM. */
	int itemId = NO_ITEM;
	/** Its full size, where GameUnits.NORMAL_SCALE is the item's own size. */
	int scale = GameUnits.NORMAL_SCALE;
	/** How long it takes to grow in, in seconds; 0 starts at full size. */
	double growIn;
	/** How long it takes to shrink away before it expires, in seconds; 0 just goes. */
	double shrinkOut;
	/** The size step shown now, or NOTHING_SHOWN. */
	int shownSize = NOTHING_SHOWN;
	/** How it moves, or null for one that flies in a plain arc. */
	PropPath path;
	/** What it wears while it follows a path. */
	PropLook look;
	/** The model it shows now, so it's only set when it changes. */
	Model shownModel;

	/**
	 * WHAT: Wraps a game object as a prop.
	 * FUNCTION: Stores the object, group, plane and view; Props.launch() fills in the flight.
	 * WHY: Only Props makes props, so every one is tracked and tidied up.
	 * PRE: object and group aren't null; view is a worldview's id.
	 * POST: The prop exists but isn't tracked until launch() adds it.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	Prop(RuneLiteObject object, PropGroup group, int plane, int view)
	{
		this.object = object;
		this.group = group;
		this.plane = plane;
		this.view = view;
	}

	/**
	 * WHAT: Sets this prop up to grow in and shrink away.
	 * FUNCTION: Stores the item, its full size, and how long it grows and shrinks; update() uses Props.sizeAt().
	 * WHY: Items popping into existence at full size looked abrupt. Growing in with a little overshoot and shrinking
	 * out is much softer.
	 * PRE: item is the id of the item shown; an id of 0 or less is never resized. fullScale is its size, where
	 * GameUnits.NORMAL_SCALE is the item's own. Times are in seconds, 0 for none.
	 * POST: update() will size the prop over time.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if fullScale is below 1, or a time is negative or not a real number.
	 */
	public void resize(int item, int fullScale, double growSeconds, double shrinkSeconds)
	{
		Checks.atLeast(fullScale, 1, "fullScale");
		Checks.notNegative(growSeconds, "growSeconds");
		Checks.notNegative(shrinkSeconds, "shrinkSeconds");
		itemId = item;
		scale = fullScale;
		growIn = growSeconds;
		shrinkOut = shrinkSeconds;
	}
}
