package com.yayufi.retree;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.Model;
import net.runelite.api.ObjectComposition;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.coords.LocalPoint;

// The same game object persists across planting, checking health, harvesting
// and chopping. Resolve its current form every game tick, even while active.
final class FarmTrees
{
    private static final class Plot
    {
        FarmModel model;
        TreeVisuals.Mode mode;
        GameObject canopy;
        RuneLiteObject visual;
    }

    private final Map<GameObject, Plot> plots = new IdentityHashMap<>();
    private final TreeVisuals visuals;

    FarmTrees(TreeVisuals visuals)
    {
        this.visuals = visuals;
    }

    void track(GameObject patch)
    {
        plots.computeIfAbsent(patch, ignored -> new Plot());
    }

    void despawn(GameObject object)
    {
        Plot plot = plots.remove(object);
        if (plot != null)
        {
            release(object, plot);
        }
        else if (!plots.isEmpty())
        {
            plots.forEach((patch, active) ->
            {
                if (active.canopy == object)
                {
                    release(patch, active);
                }
            });
        }
    }

    void setLevel(int plane)
    {
        for (Plot plot : plots.values())
        {
            if (plot.visual != null)
            {
                plot.visual.setLevel(plane);
            }
        }
    }

    void forEach(BiConsumer<GameObject, RuneLiteObject> action)
    {
        plots.forEach((patch, plot) ->
        {
            if (plot.visual != null)
            {
                action.accept(patch, plot.visual);
            }
        });
    }

    void clear()
    {
        plots.forEach(this::release);
        plots.clear();
    }

    private void release(GameObject patch, Plot plot)
    {
        if (plot.visual != null)
        {
            visuals.restore(patch);
            if (plot.canopy != null)
            {
                visuals.restore(plot.canopy);
            }
            plot.visual.setActive(false);
            plot.visual = null;
            plot.canopy = null;
            plot.model = null;
        }
    }

    private static int form(Client client, int id)
    {
        ObjectComposition parent = client.getObjectDefinition(id);
        if (parent == null || parent.getImpostorIds() == null)
        {
            return -1;
        }
        ObjectComposition child = parent.getImpostor();
        return child == null ? -1 : child.getId();
    }

    // Oak and mahogany crowns are separate objects visible from below,
    // placed on the next plane at the very same physical height as the trunk.
    private static GameObject canopy(Client client, GameObject patch, FarmModel kind)
    {
        int id = FarmModel.topParent(patch.getId());
        GameObject top = UpperCanopy.find(patch, id, 0);
        return top != null && form(client, id) == kind.topForm ? top : null;
    }

    void update(Client client, TreeRange range, TreeVisuals.Mode mode, int plane)
    {
        if (plots.isEmpty())
        {
            return;
        }
        plots.forEach((patch, plot) ->
        {
            LocalPoint location = patch.getLocalLocation();
            // Never layer fruit over a second set on a renderer that cannot
            // suppress the original. A failed load must reveal the live crop.
            if (!range.contains(patch, plot.visual != null) || !visuals.canReplace(patch))
            {
                release(patch, plot);
                return;
            }
            int id = patch.getId();
            FarmModel kind = FarmModel.forForm(id, form(client, id));
            GameObject top = kind != null && kind.topForm != 0 ? canopy(client, patch, kind) : null;
            if (kind == null || (kind.topForm != 0 && (top == null || !visuals.canReplace(top))))
            {
                release(patch, plot);
                return;
            }
            if (plot.model == kind && plot.mode == mode && plot.canopy == top && plot.visual.isActive())
            {
                visuals.replace(patch);
                if (top != null)
                {
                    visuals.replace(top);
                }
                return;
            }
            release(patch, plot);
            int orientation = patch.getOrientation();
            Model model = kind.build(client, (orientation >>> 9) & 3, mode);
            if (model == null)
            {
                return;
            }
            RuneLiteObject visual = RetreePlugin.place(client, patch, location, plane, orientation, model,
                mode == TreeVisuals.Mode.HD && kind.needsLeafSorting());
            if (!visual.isActive())
            {
                return;
            }
            plot.model = kind;
            plot.mode = mode;
            plot.canopy = top;
            plot.visual = visual;
            visuals.replace(patch);
            if (top != null)
            {
                visuals.replace(top);
            }
        });
    }
}
