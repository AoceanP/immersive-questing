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
import com.immersivequesting.kit.props.Prop;
import com.immersivequesting.kit.props.PropGroup;
import com.immersivequesting.kit.props.PropPath;
import com.immersivequesting.kit.props.Props;
import java.util.function.DoubleSupplier;

/** Puts the models of your rewards in the world. */
final class ItemShow
{
	/** Shows the models. */
	private final Props props;
	/** Loads them. */
	private final CentredModels models;
	/** The time, in seconds. */
	private final DoubleSupplier clock;
	/** The floor you're on. */
	private int plane;

	/** Joins the parts together. */
	ItemShow(Props props, CentredModels models, DoubleSupplier clock)
	{
		this.props = Checks.notNull(props, "props");
		this.models = Checks.notNull(models, "models");
		this.clock = Checks.notNull(clock, "clock");
	}

	/** Notes the floor you're on. */
	void setPlane(int floor)
	{
		plane = floor;
	}

	/** Shows an item on a path for some seconds, and says whether it could. */
	boolean show(int itemId, PropPath path, double seconds)
	{
		double size = models.rewardSize(itemId);
		if (models.item(itemId, size) == null)
		{
			return false;
		}
		double now = clock.getAsDouble();
		Prop prop = props.launch((share, at) -> models.item(itemId, share * size), PropGroup.FLOATING, plane, path,
			now);
		if (prop == null)
		{
			return false;
		}
		prop.expires = now + seconds;
		return true;
	}

	/** Takes every model out of the world. */
	void clear()
	{
		props.clear(null);
	}

	/** Takes every model out of the world and forgets the kept ones. */
	void shutDown()
	{
		props.shutDown();
		models.clear();
	}
}
