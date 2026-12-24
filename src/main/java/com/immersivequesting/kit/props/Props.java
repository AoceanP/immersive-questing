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
import com.immersivequesting.kit.core.Motion;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.Perspective;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Looks after every 3D model a plugin puts in the world.
 * FUNCTION: launch() makes a prop and tells it where to fly. Once a frame, update() moves each prop along its arc,
 * spins it, grows or shrinks it, and removes it once its time is up. getModels() builds the models they wear. A prop
 * can follow a PropPath instead of an arc.
 * WHY: Particles are flat shapes; props are the real game models that make an effect feel solid. With all of this in
 * one place, the timing, sizing and tidying up are handled the same way everywhere.
 * PRE: Client thread, because game objects may only be touched there. Spots are in local units, heights are above
 * the ground, and times are in seconds on whatever clock the plugin passes to update().
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class Props
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(Props.class);
	/** The shortest a flight can be, in seconds, so one with no length can't divide by zero. */
	public static final double MIN_FLIGHT_SECONDS = 0.001;
	/** Growing in: the size it starts at, as a share of full size. */
	public static final double GROW_START_SIZE = 0.3;
	/** Growing in: the size it overshoots to before it settles. */
	public static final double GROW_PEAK_SIZE = 1.12;
	/** Growing in: how far through it reaches that peak, 0 to 1. */
	public static final double GROW_PEAK_AT = 0.7;
	/** Landing: how far through the flight its hop starts, 0 to 1 ... */
	public static final double LAND_HOP_FROM = 0.7;
	/** ... and how high it goes, in local units, before it fades out. */
	public static final double LAND_HOP_HEIGHT = 10;
	/** A prop that changes size is shown at this many sizes up to full, so each item needs few models. */
	public static final int SIZE_STEPS = 8;
	/** The smallest scale a shrinking prop is drawn at, so its model never collapses. */
	public static final int SMALLEST_SCALE = 16;

	/** The game client, for making objects and reading the ground. */
	private final Client client;
	/** The models props wear. */
	private final PropModels models;
	/** Every prop there is, oldest first. */
	private final List<Prop> props = new ArrayList<>();
	/** The worldview new props go in. */
	private int view = WorldView.TOPLEVEL;
	/** Filled in by each path in turn, once a frame. */
	private final PropPose pose = new PropPose();

	/**
	 * WHAT: Makes an empty prop manager.
	 * FUNCTION: Stores the client and makes its own PropModels.
	 * WHY: A plugin makes one when it starts and keeps it until it stops.
	 * PRE: None.
	 * POST: No props exist yet, and new ones would go in the main world.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if client is null.
	 */
	public Props(Client client)
	{
		this.client = Checks.notNull(client, "client");
		this.models = new PropModels(client);
	}

	/**
	 * WHAT: The models props wear.
	 * FUNCTION: Returns this manager's own PropModels.
	 * WHY: An effect asks it for the model to launch, and a resized prop shares the same cache.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the models, never null
	 * THROWS: Nothing.
	 */
	public PropModels getModels()
	{
		return models;
	}

	/**
	 * WHAT: Sets which worldview new props go in: the main world, or your boat.
	 * FUNCTION: Stores it; every launch() after this uses it.
	 * WHY: On a Sailing boat, props must live in the boat's worldview so they sail along with you instead of being
	 * left in the sea.
	 * PRE: id is a worldview's id.
	 * POST: Props launched from now on go into that worldview.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void setView(int id)
	{
		view = id;
	}

	/**
	 * WHAT: Throws a model through the air from one spot to another.
	 * FUNCTION: In order:
	 * 1. Makes a new object in the world wearing the model, and wraps it as a Prop.
	 * 2. Writes down the trip: where from, where to, how high it arcs (peak) and how long it takes (duration, never
	 *    less than MIN_FLIGHT_SECONDS).
	 * 3. Puts it at the start, shows it, and adds it to the list so update() moves it every frame.
	 * WHY: An item can fly from one spot to another.
	 * PRE: Client thread. now is when the flight starts; one in the future waits unseen until then. bounce adds a
	 * small hop as it lands. orientation is in game turn units.
	 * POST: A new object is in the world, unless null is returned.
	 * RETURN: the prop, so the effect can add a spin or a size, or null if there was no model or the view it would go
	 * in has gone, as when a boat sails off
	 * THROWS: NullPointerException if group is null; IllegalArgumentException if a spot, height, peak or time isn't
	 * a real number, or duration is negative.
	 */
	public Prop launch(Model model, PropGroup group, int plane, double fromX, double fromY, double fromZ, double toX,
		double toY, double toZ, double peak, double duration, boolean bounce, int orientation, double now)
	{
		Checks.notNull(group, "group");
		Checks.finite(fromX, "fromX");
		Checks.finite(fromY, "fromY");
		Checks.finite(fromZ, "fromZ");
		Checks.finite(toX, "toX");
		Checks.finite(toY, "toY");
		Checks.finite(toZ, "toZ");
		Checks.finite(peak, "peak");
		Checks.notNegative(duration, "duration");
		Checks.finite(now, "now");
		if (model == null || client.getWorldView(view) == null)
		{
			return null;
		}
		RuneLiteObject object = client.createRuneLiteObject();
		object.setModel(model);
		object.setOrientation(orientation);
		Prop p = new Prop(object, group, plane, view);
		p.fromX = fromX;
		p.fromY = fromY;
		p.fromZ = fromZ;
		p.toX = toX;
		p.toY = toY;
		p.toZ = toZ;
		p.peak = peak;
		p.start = now;
		p.duration = Math.max(MIN_FLIGHT_SECONDS, duration);
		p.bounce = bounce;
		p.baseOrientation = orientation;
		place(p, fromX, fromY, fromZ);
		object.setActive(true);
		props.add(p);
		return p;
	}

	/**
	 * WHAT: Puts a prop in the world that follows a path.
	 * FUNCTION: Makes the object and tracks it. It stays hidden until its time comes; from then on update() puts it on
	 * the path and moves it. It's also hidden whenever its size is 0.
	 * WHY: A path is one smooth rule for the whole trip, where an arc needs a hop tacked on at the end.
	 * PRE: Client thread. now is on the clock update() is given; it may be in the future, to start later.
	 * POST: The prop is tracked. It stays until it leaves, expires or is cleared.
	 * RETURN: the prop, or null if its worldview is gone
	 * THROWS: NullPointerException if look, group or path is null; IllegalArgumentException if now isn't
	 * a real number.
	 */
	public Prop launch(PropLook look, PropGroup group, int plane, PropPath path, double now)
	{
		Checks.notNull(look, "look");
		Checks.notNull(group, "group");
		Checks.notNull(path, "path");
		Checks.finite(now, "now");
		if (client.getWorldView(view) == null)
		{
			return null;
		}
		Prop p = new Prop(client.createRuneLiteObject(), group, plane, view);
		p.look = look;
		p.path = path;
		p.start = now;
		props.add(p);
		return p;
	}

	/**
	 * WHAT: How big a prop should be right now, as a share of full size.
	 * FUNCTION: Growing in, it swells from GROW_START_SIZE to GROW_PEAK_SIZE and settles back to 1, a little
	 * overshoot that looks bouncy. Shrinking out, it eases down to 0. Otherwise it's 1.
	 * WHY: Plain maths, apart from the game, so tests can check every moment.
	 * PRE: age is seconds since its current flight began, so a prop with a grow time grows in again on each flight;
	 * left is seconds until it goes. growIn and shrinkOut are in seconds, 0 for none.
	 * POST: Nothing changes.
	 * RETURN: the size, 0 to GROW_PEAK_SIZE
	 * THROWS: Nothing.
	 */
	public static double sizeAt(double age, double left, double growIn, double shrinkOut)
	{
		double size = 1;
		if (growIn > 0 && age < growIn)
		{
			double u = Motion.clamp(age / growIn);
			size = u < GROW_PEAK_AT
				? GROW_START_SIZE + (GROW_PEAK_SIZE - GROW_START_SIZE) * Motion.smooth(u / GROW_PEAK_AT)
				: GROW_PEAK_SIZE - (GROW_PEAK_SIZE - 1) * Motion.smooth((u - GROW_PEAK_AT) / (1 - GROW_PEAK_AT));
		}
		if (shrinkOut > 0 && left < shrinkOut)
		{
			size *= Motion.smooth(Math.max(0, left) / shrinkOut);
		}
		return size;
	}

	/**
	 * WHAT: Moves, spins and sizes every prop, once a frame.
	 * FUNCTION: For each prop: removes it if isOver(), hides it if it's still waiting to start (showing()), and
	 * otherwise lets animate() move it on. Each is handled inside its own try, so one that fails is removed and the
	 * rest keep moving.
	 * WHY: Called every frame with the real time, so everything stays smooth at any frame rate.
	 * PRE: Client thread. now is the current time, on the same clock launch() was given.
	 * POST: Props are moved or removed.
	 * RETURN: Nothing.
	 * THROWS: IllegalArgumentException if now isn't a real number. A prop that fails is logged at debug level with
	 * its item's id.
	 */
	public void update(double now)
	{
		Checks.finite(now, "now");
		Iterator<Prop> it = props.iterator();
		while (it.hasNext())
		{
			Prop p = it.next();
			try
			{
				if (isOver(p, now))
				{
					p.object.setActive(false);
					it.remove();
				}
				else if (p.path != null)
				{
					follow(p, now);
				}
				else if (showing(p, now))
				{
					animate(p, now);
				}
			}
			catch (RuntimeException e)
			{
				// A prop that can't be moved is taken out, so it never gets stuck or breaks the others.
				LOG.debug("Removed the prop for item {} after an error", p.itemId, e);
				it.remove();
				hide(p);
			}
		}
	}

	/**
	 * WHAT: Moves one prop along its path.
	 * FUNCTION: In order:
	 * 1. Hides it if it hasn't started yet.
	 * 2. Asks its path where it is.
	 * 3. Adds the little hops of a stir, if it's at rest, and the turns of a rock.
	 * 4. Lifts and shrinks it if it's leaving.
	 * 5. Puts it there in the model its look picks for that size, or hides it if there's nothing to see.
	 * WHY: Everything that can happen to it is added up into one pose, so no two of them can fight over it.
	 * PRE: Client thread. The prop follows a path.
	 * POST: The object is where it should be, or hidden.
	 * RETURN: Nothing.
	 * THROWS: Whatever its path or look throws; update() removes the prop.
	 */
	private void follow(Prop p, double now)
	{
		double age = now - p.start;
		if (age < 0)
		{
			return;
		}
		pose.reset();
		p.path.at(age, pose);
		Model model = pose.size > 0 ? p.look.model(pose.size, now) : null;
		if (model != null && model != p.shownModel)
		{
			p.object.setModel(model);
			p.shownModel = model;
		}
		boolean show = pose.size > 0 && p.shownModel != null;
		if (show)
		{
			// To the nearest whole unit. place() cuts the rest off, which would make a resting prop flicker by one.
			place(p, Math.rint(pose.x), Math.rint(pose.y), Math.rint(pose.z));
			p.object.setOrientation((int) Math.round(pose.orientation) & GameUnits.TURN_MASK);
		}
		if (p.object.isActive() != show)
		{
			p.object.setActive(show);
		}
	}

	/**
	 * WHAT: Whether a prop's time is up.
	 * FUNCTION: True once now reaches expires, or when the worldview it lives in is gone.
	 * WHY: A boat's worldview goes away when it leaves the scene, and its props must go with it.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: true if it should be removed
	 * THROWS: Nothing.
	 */
	private boolean isOver(Prop p, double now)
	{
		return now >= p.expires || client.getWorldView(p.view) == null;
	}

	/**
	 * WHAT: Shows or hides a prop, and says whether it has started.
	 * FUNCTION: It's hidden before its flight starts and while it's shrunk to nothing. The object is only touched
	 * when that changes.
	 * WHY: A prop that starts a moment later waits unseen.
	 * PRE: Client thread.
	 * POST: The object is shown or hidden to match.
	 * RETURN: true once its flight has started
	 * THROWS: Nothing.
	 */
	private static boolean showing(Prop p, double now)
	{
		boolean started = now >= p.start;
		boolean show = started && p.shownSize != 0;
		if (p.object.isActive() != show)
		{
			p.object.setActive(show);
		}
		return started;
	}

	/**
	 * WHAT: Moves one prop on to where and how it should be now.
	 * FUNCTION: Flies it (fly()), sizes it if it has an item (fitSize()), and turns it if it spins (turn()).
	 * WHY: update() calls it for every prop that has started.
	 * PRE: Client thread; now is at or after its start.
	 * POST: The object is moved.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void animate(Prop p, double now)
	{
		double u = Motion.clamp((now - p.start) / p.duration);
		if (u < 1 || p.bounce)
		{
			fly(p, u);
		}
		if (p.itemId > 0)
		{
			fitSize(p, now);
		}
		if (p.spinPerSecond != 0)
		{
			turn(p, now);
		}
	}

	/**
	 * WHAT: Puts a prop where it should be along its flight.
	 * FUNCTION: Eases it from start to end with an arc of p.peak on top. If it bounces, the last part of the flight
	 * (from LAND_HOP_FROM) is a small hop at the landing height instead, fading out.
	 * WHY: Eased movement and a little hop make a flat move look thrown.
	 * PRE: Client thread. u is how far through the flight it is, 0 to 1.
	 * POST: The object is moved. At the end of a bouncing flight it counts as landed, so it's not moved again.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void fly(Prop p, double u)
	{
		double move = Motion.smooth(u);
		double z = Motion.lerp(p.fromZ, p.toZ, move) + Motion.arcHeight(u, p.peak);
		if (p.bounce && u >= LAND_HOP_FROM)
		{
			z = p.toZ + hopHeight((u - LAND_HOP_FROM) / (1 - LAND_HOP_FROM), LAND_HOP_HEIGHT);
		}
		place(p, Motion.lerp(p.fromX, p.toX, move), Motion.lerp(p.fromY, p.toY, move), z);
		if (u >= 1)
		{
			p.bounce = false;
		}
	}

	/**
	 * WHAT: How high a hop is at one moment: up and down twice, the second time lower.
	 * FUNCTION: The size of one full sine wave, times the height, fading to 0 at the end.
	 * WHY: A soft landing.
	 * PRE: u is how far through the hop it is, 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the height, 0 to height
	 * THROWS: Nothing.
	 */
	private static double hopHeight(double u, double height)
	{
		return Math.abs(Math.sin(u * Math.PI * 2)) * height * (1 - u);
	}

	/**
	 * WHAT: Shows a prop at the size it should be now.
	 * FUNCTION: Rounds sizeAt() to one of SIZE_STEPS steps and swaps the model when the step changes, never drawing
	 * it below SMALLEST_SCALE. At step 0 it's hidden. If a size can't be built, it keeps the model it wears.
	 * WHY: Steps keep the model cache small: at most SIZE_STEPS sizes and an overshoot for each item.
	 * PRE: Client thread; p has an item.
	 * POST: The object wears the model for its size, or is hidden at step 0.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void fitSize(Prop p, double now)
	{
		int step = (int) Math.round(sizeAt(now - p.start, p.expires - now, p.growIn, p.shrinkOut) * SIZE_STEPS);
		if (step == p.shownSize)
		{
			return;
		}
		p.shownSize = step;
		Model model = null;
		if (step > 0)
		{
			int scale = Math.max(SMALLEST_SCALE, p.scale * step / SIZE_STEPS);
			model = models.item(p.itemId, scale);
		}
		if (model != null)
		{
			p.object.setModel(model);
		}
		p.object.setActive(step > 0);
	}

	/**
	 * WHAT: Turns a spinning prop to where it should face now.
	 * FUNCTION: spinPerSecond times the seconds since its current flight began, on top of the way it first faced.
	 * With a spinSettle the turning starts at full speed and slows to a stop over about that many seconds.
	 * WHY: A thrown item that keeps spinning on the ground looks wrong; one that settles looks real.
	 * PRE: Client thread.
	 * POST: The object faces the new way.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void turn(Prop p, double now)
	{
		double age = now - p.start;
		double turned = p.spinSettle > 0 ? p.spinSettle * (1 - Math.exp(-age / p.spinSettle)) : age;
		p.object.setOrientation((int) (p.baseOrientation + turned * p.spinPerSecond) & GameUnits.TURN_MASK);
	}

	/**
	 * WHAT: Puts a prop at a spot and height.
	 * FUNCTION: setLocation() puts the object on the ground there, then setZ() lifts it: the ground's own height
	 * minus the height wanted.
	 * WHY: The height is subtracted because in the game up is a negative number.
	 * PRE: Client thread.
	 * POST: The object is at that spot.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void place(Prop p, double x, double y, double heightAboveGround)
	{
		LocalPoint spot = new LocalPoint((int) x, (int) y, p.view);
		p.object.setLocation(spot, p.plane);
		p.object.setZ(Perspective.getTileHeight(client, spot, p.plane) - (int) heightAboveGround);
	}

	/**
	 * WHAT: Hides a prop that failed, whatever happens.
	 * FUNCTION: setActive(false), logging anything that goes wrong.
	 * WHY: If hiding it fails too, the other props must still be moved.
	 * PRE: Client thread.
	 * POST: The object is hidden, if the game allowed it.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void hide(Prop p)
	{
		try
		{
			p.object.setActive(false);
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not hide the prop for item {}", p.itemId, e);
		}
	}

	/**
	 * WHAT: Removes props straight away.
	 * FUNCTION: Hides and removes every prop in the group, or every prop when group is null.
	 * WHY: Logging out, hopping worlds and loading a new map clear everything at once, because the old spots no
	 * longer mean anything.
	 * PRE: Client thread. group may be null for all of them.
	 * POST: Those props are gone from the world.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void clear(PropGroup group)
	{
		Iterator<Prop> it = props.iterator();
		while (it.hasNext())
		{
			Prop p = it.next();
			if (group == null || p.group == group)
			{
				it.remove();
				hide(p);
			}
		}
	}

	/**
	 * WHAT: Removes everything when the plugin stops.
	 * FUNCTION: clear() for every prop, then lets the models go.
	 * WHY: When a plugin is turned off, nothing it made should stay in the world or in memory.
	 * PRE: Client thread.
	 * POST: No props exist and no models are cached.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void shutDown()
	{
		clear(null);
		models.clear();
	}
}
