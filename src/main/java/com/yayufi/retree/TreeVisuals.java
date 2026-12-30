package com.yayufi.retree;

import java.util.BitSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Constants;
import net.runelite.api.GameObject;
import net.runelite.api.Point;
import net.runelite.api.Scene;
import net.runelite.api.TileObject;
import net.runelite.api.hooks.DrawCallbacks;
import net.runelite.client.callback.RenderCallback;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.gpu.GpuPlugin;

// Only use replacement with known zone renderers. Both static scenery and
// cached dynamic objects need their original zones refreshed on a change.
final class TreeVisuals implements RenderCallback
{
    // Both zone renderers can replace native scenery. Only RuneLite GPU
    // depth-tests the extra layer behind the cutout leaves reliably.
    enum Mode { LAYERED, GPU, HD }

    private static final String HD = "117 HD";
    // GPU (legacy) draws tile by tile and can't leave out any scenery.
    private static final Set<String> ZONE_RENDERERS = Set.of(HD, "GPU (experimental)", "Region Locker GPU");
    private static final int WIDTH = Constants.EXTENDED_SCENE_SIZE / 8;
    private final Map<GameObject, Integer> zones = new IdentityHashMap<>();
    private final BitSet dirty = new BitSet();
    private Plugin owner;
    private DrawCallbacks renderer;
    private Scene scene;
    private volatile Snapshot published = new Snapshot(null, new IdentityHashMap<>());

    private static final class Snapshot
    {
        final Scene scene;
        final Map<GameObject, Integer> trees;

        Snapshot(Scene scene, Map<GameObject, Integer> trees)
        {
            this.scene = scene;
            this.trees = new IdentityHashMap<>(trees);
        }
    }

    @Override
    public boolean drawObject(Scene target, TileObject object)
    {
        // Called on the map loader as well as the client thread.
        Snapshot snapshot = published;
        return target != snapshot.scene || !snapshot.trees.containsKey(object);
    }

    // Other plugins can put a layer of their own in front of the renderer, so its
    // callbacks alone don't tell whether a plugin that can hide scenery is running.
    static Plugin graphics(DrawCallbacks callbacks, PluginManager plugins)
    {
        if (callbacks instanceof GpuPlugin)
        {
            return (GpuPlugin) callbacks;
        }
        if (callbacks != null && plugins != null)
        {
            for (Plugin plugin : plugins.getPlugins())
            {
                if ((plugin instanceof GpuPlugin || ZONE_RENDERERS.contains(String.valueOf(plugin.getName())))
                    && plugins.isPluginActive(plugin))
                {
                    return plugin;
                }
            }
        }
        return null;
    }

    static boolean isHd(Plugin plugin)
    {
        return plugin != null && HD.equals(plugin.getName());
    }

    // Trees only need a refresh when the graphics plugin itself changes, not when
    // another plugin starts or stops passing its calls along.
    Mode begin(Scene current, DrawCallbacks callbacks, Plugin graphics)
    {
        if (graphics != owner || scene != current)
        {
            reset(callbacks);
            owner = graphics;
            scene = current;
        }
        renderer = callbacks;
        return owner == null ? Mode.LAYERED : isHd(owner) ? Mode.HD : Mode.GPU;
    }

    private static int zoneOf(GameObject tree)
    {
        Point min = tree.getSceneMinLocation();
        if (min == null)
        {
            return -1;
        }
        int x = (min.getX() + TreeRange.OFFSET) >> 3;
        int y = (min.getY() + TreeRange.OFFSET) >> 3;
        return x >= 0 && y >= 0 && x < WIDTH && y < WIDTH ? x * WIDTH + y : -1;
    }

    boolean canReplace(GameObject tree)
    {
        return owner != null && zoneOf(tree) >= 0;
    }

    void replace(GameObject tree)
    {
        if (owner == null || zones.containsKey(tree))
        {
            return;
        }
        int zone = zoneOf(tree);
        if (zone >= 0)
        {
            zones.put(tree, zone);
            dirty.set(zone);
        }
    }

    void restore(GameObject tree)
    {
        Integer zone = zones.remove(tree);
        if (zone != null)
        {
            dirty.set(zone);
        }
    }

    void flush()
    {
        if (dirty.isEmpty())
        {
            return;
        }
        published = new Snapshot(scene, zones);
        for (int i = dirty.nextSetBit(0); i >= 0; i = dirty.nextSetBit(i + 1))
        {
            renderer.invalidateZone(scene, i / WIDTH, i % WIDTH);
        }
        dirty.clear();
    }

    void reset(DrawCallbacks current)
    {
        // A renderer that has just taken over loaded its scenery without these trees.
        if (current != null)
        {
            renderer = current;
            zones.values().forEach(dirty::set);
            zones.clear();
            flush();
        }
        zones.clear();
        dirty.clear();
        owner = null;
        renderer = null;
        scene = null;
        published = new Snapshot(null, zones);
    }
}
