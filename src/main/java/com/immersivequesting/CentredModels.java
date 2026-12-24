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
import java.util.LinkedHashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The items' own models, moved so they stand on the ground and turn round their own middle. */
final class CentredModels
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(CentredModels.class);
	/** How many sizes there are up to the normal one. Fewer sizes means fewer models to keep. */
	static final int SIZE_STEPS = 32;
	/** The most finished models to keep, so a long session can't fill the memory. */
	static final int MOST_MODELS = 256;
	/** The most dressed models to keep. */
	static final int MOST_BASES = 32;
	/** How wide or tall a reward should look. */
	static final double REWARD_REACH = 46;
	/** The smallest a reward is shown. */
	static final double SMALLEST_REWARD = 0.55;
	/** The biggest a reward is shown. */
	static final double BIGGEST_REWARD = 3;

	/** Keeps a number of models. When it's full, the one used longest ago goes. */
	private static final class NewestModels<K, V> extends LinkedHashMap<K, V>
	{
		/** Java asks for this on a class that can be saved. This one never is. */
		private static final long serialVersionUID = 1;
		/** How many a new store has room for. */
		private static final int FIRST_ROOM = 16;
		/** How full it gets before it makes more room. */
		private static final float FULL_SHARE = 0.75f;
		/** The most it keeps. */
		private final int most;

		/** Starts empty. */
		private NewestModels(int most)
		{
			super(FIRST_ROOM, FULL_SHARE, true);
			this.most = most;
		}

		/** Drops the model used longest ago once there are too many. */
		@Override
		protected boolean removeEldestEntry(Map.Entry<K, V> eldest)
		{
			return size() > most;
		}
	}

	/** Loads the models. */
	private final Client client;
	/** Models that are dressed and centred, but not sized or lit yet. */
	private final Map<Integer, ModelData> bases = new NewestModels<>(MOST_BASES);
	/** Finished models, by item and size. */
	private final Map<String, Model> finished = new NewestModels<>(MOST_MODELS);

	/** Sets up an empty store. */
	CentredModels(Client client)
	{
		this.client = Checks.notNull(client, "client");
	}

	/** An item's model at some size, or null if it won't load. */
	Model item(int itemId, double size)
	{
		int scale = stepped(size);
		String key = itemId + ":" + scale;
		Model model = finished.get(key);
		if (model != null)
		{
			return model;
		}
		try
		{
			ModelData base = base(itemId);
			if (base == null)
			{
				return null;
			}
			model = base.shallowCopy().cloneVertices().scale(scale, scale, scale).light();
			finished.put(key, model);
			return model;
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not build item {}", itemId, e);
			return null;
		}
	}

	/** How big to show an item, so a ring can be seen as well as a shield. */
	double rewardSize(int itemId)
	{
		try
		{
			ModelData base = base(itemId);
			if (base == null)
			{
				return 1;
			}
			double far = 1;
			for (int i = 0; i < base.getVerticesCount(); i++)
			{
				far = Math.max(far, 2 * Math.hypot(base.getVerticesX()[i], base.getVerticesZ()[i]));
				far = Math.max(far, -base.getVerticesY()[i]);
			}
			return Math.max(SMALLEST_REWARD, Math.min(BIGGEST_REWARD, REWARD_REACH / far));
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not measure item {}", itemId, e);
			return 1;
		}
	}

	/** Forgets every model. */
	void clear()
	{
		bases.clear();
		finished.clear();
	}

	/** The nearest size there is, in the game's own units. */
	static int stepped(double size)
	{
		return Math.max(1, (int) Math.round(size * SIZE_STEPS)) * GameUnits.NORMAL_SCALE / SIZE_STEPS;
	}

	/** A dressed and centred model, made now if it isn't kept yet. */
	private ModelData base(int itemId)
	{
		ModelData base = bases.get(itemId);
		if (base == null)
		{
			base = dressedItem(itemId);
			if (base != null)
			{
				centre(base);
				bases.put(itemId, base);
			}
		}
		return base;
	}

	/** Loads a model as a copy we may change, or null if the game doesn't have it. */
	private ModelData load(int modelId)
	{
		ModelData data = client.loadModelData(modelId);
		return data == null ? null : data.shallowCopy().cloneVertices().cloneColors();
	}

	/** Loads an item and dresses it. */
	private ModelData dressedItem(int itemId)
	{
		ItemComposition item = client.getItemDefinition(itemId);
		ModelData data = item == null || item.getInventoryModel() <= 0 ? null : load(item.getInventoryModel());
		if (data == null || item.getColorToReplace() == null || item.getColorToReplaceWith() == null)
		{
			return data;
		}
		short[] from = item.getColorToReplace();
		short[] to = item.getColorToReplaceWith();
		for (int i = 0; i < Math.min(from.length, to.length); i++)
		{
			data.recolor(from[i], to[i]);
		}
		return data;
	}

	/** Moves a model so its middle is at the spot it stands on. In the game's models, down is the bigger number. */
	private static void centre(ModelData data)
	{
		int count = data.getVerticesCount();
		data.translate(-middle(data.getVerticesX(), count), -Math.round(highest(data.getVerticesY(), count)),
			-middle(data.getVerticesZ(), count));
	}

	/** Halfway between the lowest and the highest number. */
	private static int middle(float[] numbers, int count)
	{
		float low = Float.MAX_VALUE;
		for (int i = 0; i < count; i++)
		{
			low = Math.min(low, numbers[i]);
		}
		return Math.round((low + highest(numbers, count)) / 2);
	}

	/** The highest number. */
	private static float highest(float[] numbers, int count)
	{
		float high = -Float.MAX_VALUE;
		for (int i = 0; i < count; i++)
		{
			high = Math.max(high, numbers[i]);
		}
		return high;
	}
}
