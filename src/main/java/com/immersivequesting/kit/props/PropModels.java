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
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Builds the 3D models props wear, from the game's own items, and keeps them.
 * FUNCTION: item() looks in the cache first. If the model isn't there it loads the game's copy, clones it, changes the
 * clone's colours and size, lights it, and keeps the result.
 * WHY: Making a model is slow and the same few are used again and again, so each is built once. Working on a clone
 * means the game's own copy is never changed.
 * PRE: Client thread, because the game's models may only be read there.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
public final class PropModels
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(PropModels.class);

	/** The game client, for the items and models. */
	private final Client client;
	/** Every model built so far, by what it was made from. */
	private final Map<String, Model> cache = new HashMap<>();

	/**
	 * WHAT: Makes a model builder with nothing cached.
	 * FUNCTION: Stores the client.
	 * WHY: Props makes one for itself.
	 * PRE: None.
	 * POST: The cache is empty.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException if client is null.
	 */
	public PropModels(Client client)
	{
		this.client = Checks.notNull(client, "client");
	}

	/**
	 * WHAT: An item's 3D model, at any size.
	 * FUNCTION: Hands back the cached copy for this item and scale, if there is one. Otherwise it loads the item's
	 * model, clones it, puts on the item's colour swaps (recolour()), resizes it unless scale is
	 * GameUnits.NORMAL_SCALE, then lights it and keeps it.
	 * WHY: Every item prop wears one of these.
	 * PRE: Client thread.
	 * POST: The model may be added to the cache.
	 * RETURN: the model, or null if the item has none or it couldn't be built
	 * THROWS: IllegalArgumentException if scale is below 1. Errors while building are logged with the item's id
	 * and give null.
	 */
	public Model item(int itemId, int scale)
	{
		// Checked before the try, so a bad argument is reported as a bug instead of quietly giving no model.
		Checks.atLeast(scale, 1, "scale");
		try
		{
			String key = itemId + ":" + scale;
			Model cached = cache.get(key);
			if (cached != null)
			{
				return cached;
			}
			ItemComposition item = client.getItemDefinition(itemId);
			if (item == null || item.getInventoryModel() <= 0)
			{
				return null;
			}
			ModelData data = client.loadModelData(item.getInventoryModel());
			if (data == null)
			{
				return null;
			}
			data = data.shallowCopy().cloneVertices().cloneColors();
			recolour(data, item.getColorToReplace(), item.getColorToReplaceWith());
			if (scale != GameUnits.NORMAL_SCALE)
			{
				data.scale(scale, scale, scale);
			}
			return keep(key, data.light());
		}
		catch (RuntimeException e)
		{
			// Model data that can't be read means no prop, never a crash.
			LOG.debug("Could not build the model for item {} (scale {})", itemId, scale, e);
			return null;
		}
	}

	/**
	 * WHAT: Lets every kept model go.
	 * FUNCTION: Empties the cache.
	 * WHY: A plugin that's turned off shouldn't hold on to memory.
	 * PRE: Client thread.
	 * POST: The next item() builds its model again.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	public void clear()
	{
		cache.clear();
	}

	/**
	 * WHAT: Keeps a finished model and hands it straight back.
	 * FUNCTION: Puts it in the cache under its key, unless the game gave none.
	 * WHY: item() ends this way.
	 * PRE: key isn't null.
	 * POST: The model is cached.
	 * RETURN: the model, which may be null
	 * THROWS: Nothing.
	 */
	private Model keep(String key, Model model)
	{
		if (model != null)
		{
			cache.put(key, model);
		}
		return model;
	}

	/**
	 * WHAT: Puts an item's colour swaps on a model.
	 * FUNCTION: recolor() for each pair of colours; nothing if either list is missing.
	 * WHY: The game stores one model and a list of swaps for each version of it.
	 * PRE: data's colours are a clone, not the game's own.
	 * POST: The model wears the swapped colours.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void recolour(ModelData data, short[] from, short[] to)
	{
		if (from == null || to == null)
		{
			return;
		}
		for (int i = 0; i < Math.min(from.length, to.length); i++)
		{
			data.recolor(from[i], to[i]);
		}
	}

}
