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
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPCComposition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Reads the game's own people, scenery and items as plain triangles, standing the way they stand in the game. */
final class StoryModels
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(StoryModels.class);
	/** What the game marks a face with that it never draws. */
	static final int HIDDEN_FACE = -2;
	/** Faces more see-through than this can't be seen. */
	static final int UNSEEN_FACE = 250;
	/** Means a face has no picture on it. */
	static final short NO_TEXTURE = -1;

	/** Loads the models. */
	private final Client client;
	/** Knows how scenery is built. */
	private final Stories stories;

	/** Joins the parts together. */
	StoryModels(Client client, Stories stories)
	{
		this.client = Checks.notNull(client, "client");
		this.stories = Checks.notNull(stories, "stories");
	}

	/** Reads a model, or null if the game can't give it. */
	GameShape load(StoryPart part)
	{
		try
		{
			switch (part.kind)
			{
				case NPC:
					return person(part);
				case SCENERY:
					return scenery(part);
				default:
					return item(part);
			}
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not read {}", part.key(), e);
			return null;
		}
	}

	/** Reads a person or a creature. */
	private GameShape person(StoryPart part)
	{
		NPCComposition npc = client.getNpcDefinition(part.id);
		ModelData data = npc == null ? null : dressed(npc.getModels(), npc.getColorToReplace(),
			npc.getColorToReplaceWith());
		return data == null ? null : shape(data, part.kind, part.pose, npc.getWidthScale(), npc.getHeightScale(),
			npc.getWidthScale());
	}

	/** Reads a piece of scenery. */
	private GameShape scenery(StoryPart part)
	{
		SceneryBuild build = stories.scenery(part.id);
		ModelData data = build == null ? null : dressed(build.models, build.from, build.to);
		return data == null ? null : shape(data, part.kind, build.pose, build.size[0], build.size[1], build.size[2]);
	}

	/** Reads an item. */
	private GameShape item(StoryPart part)
	{
		ItemComposition item = client.getItemDefinition(part.id);
		if (item == null)
		{
			return null;
		}
		int[] models = new int[1];
		models[0] = item.getInventoryModel();
		ModelData data = dressed(models, item.getColorToReplace(), item.getColorToReplaceWith());
		return data == null ? null : shape(data, part.kind, StoryPart.NO_POSE, GameUnits.NORMAL_SCALE,
			GameUnits.NORMAL_SCALE, GameUnits.NORMAL_SCALE);
	}

	/** Loads some models as one and changes its colours, or null if one of them isn't there. */
	private ModelData dressed(int[] models, short[] from, short[] to)
	{
		if (models == null)
		{
			return null;
		}
		List<ModelData> loaded = new ArrayList<>();
		for (int model : models)
		{
			if (model < 0)
			{
				continue;
			}
			ModelData data = client.loadModelData(model);
			if (data == null)
			{
				return null;
			}
			loaded.add(data);
		}
		if (loaded.isEmpty())
		{
			return null;
		}
		// The game keeps its own copy of every model, so ours is copied before it's changed.
		ModelData all = loaded.size() == 1 ? loaded.get(0).shallowCopy()
			: client.mergeModels(loaded.toArray(new ModelData[0]));
		all = all.cloneColors();
		for (int i = 0; from != null && to != null && i < Math.min(from.length, to.length); i++)
		{
			all.recolor(from[i], to[i]);
		}
		return all;
	}

	/** Turns a model into triangles. */
	private GameShape shape(ModelData data, StoryPart.Kind kind, int pose, int wide, int high, int deep)
	{
		Model still = data.light();
		int[] marks = still.getFaceColors3();
		// The game reuses one set of numbers for every model in a pose, so they're read before anything else is posed.
		Model model = posed(still, pose);
		float[] xs = model.getVerticesX();
		float[] ys = model.getVerticesY();
		float[] zs = model.getVerticesZ();
		Vec[] spots = new Vec[model.getVerticesCount()];
		for (int i = 0; i < spots.length; i++)
		{
			// In the game's models down is the bigger number.
			spots[i] = new Vec(xs[i] * wide / GameUnits.NORMAL_SCALE, zs[i] * deep / GameUnits.NORMAL_SCALE,
				-ys[i] * high / GameUnits.NORMAL_SCALE);
		}
		byte[] seeThrough = data.getFaceTransparencies();
		List<GameShape.Face> faces = new ArrayList<>();
		for (int i = 0; i < data.getFaceCount(); i++)
		{
			int clear = seeThrough == null ? 0 : seeThrough[i] & 255;
			if (clear > UNSEEN_FACE || marks != null && marks[i] == HIDDEN_FACE)
			{
				continue;
			}
			faces.add(new GameShape.Face(spots[data.getFaceIndices1()[i]], spots[data.getFaceIndices2()[i]],
				spots[data.getFaceIndices3()[i]], GameColours.rgb(colour(data, i)), 1 - clear / 255.0));
		}
		return faces.isEmpty() ? null : new GameShape(faces, kind);
	}

	/** The model in the first moment of an animation, or as it is without one. */
	private Model posed(Model still, int pose)
	{
		Animation animation = pose == StoryPart.NO_POSE ? null : client.loadAnimation(pose);
		Model model = animation == null ? null : client.applyTransformations(still, animation, 0, null, 0);
		return model == null ? still : model;
	}

	/** A face's colour in the game's own numbers. A face with a picture on it gets the picture's usual colour. */
	private int colour(ModelData data, int face)
	{
		short[] pictures = data.getFaceTextures();
		boolean plain = pictures == null || pictures[face] == NO_TEXTURE;
		return plain ? data.getFaceColors()[face] : client.getTextureProvider().getDefaultColor(pictures[face]);
	}
}
