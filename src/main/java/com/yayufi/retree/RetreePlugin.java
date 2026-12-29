package com.yayufi.retree;

import com.google.inject.Provides;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.Player;
import net.runelite.api.Renderable;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.hooks.DrawCallbacks;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.gpu.GpuPlugin;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
    name = "Taller Trees",
    description = "Gives trees more natural proportions.",
    tags = {"trees", "forest", "scenery", "immersive"}
)
public class RetreePlugin extends Plugin
{
    private static final int YNYSDAIL_REGION = 8758;

    @Inject Client client;
    @Inject ClientThread clientThread;

    @Inject ConfigManager config;
    @Inject PluginManager plugins;
    @Inject RenderCallbackManager callbacks;
    @Inject OverlayManager overlays;
    @Inject PlayerOutline outline;
    private final TreeVisuals visuals = new TreeVisuals();
    private final FarmTrees farms = new FarmTrees(visuals);
    private static final class Shared
    {
        final ModelData mesh;
        final Model[] directions = new Model[4];

        Shared(ModelData mesh)
        {
            this.mesh = mesh;
        }
    }

    private boolean registered;
    private boolean autumn;
    private TreeVisuals.Mode modelMode = TreeVisuals.Mode.LAYERED;

    @Provides
    TallerTreesConfig provideConfig(ConfigManager manager)
    {
        return manager.getConfig(TallerTreesConfig.class);
    }

    @Override
    protected void startUp()
    {
        callbacks.register(visuals);
        overlays.add(outline);
        registered = true;
    }

    // A null value marks a spirit tree whose current form must be checked in range.
    private final Map<GameObject, Crown> trees = new IdentityHashMap<>();
    private final Map<GameObject, RuneLiteObject> active = new IdentityHashMap<>();
    private final Map<GameObject, GameObject> acaciaTops = new IdentityHashMap<>();
    // Identical trees facing the same direction can stand on different slopes.
    private final Map<GameObject, Model> grounded = new IdentityHashMap<>();
    private final Map<Autumn, Map<Crown, Shared>> models = new EnumMap<>(Autumn.class);
    private Scene scene;
    private int baseX;
    private int baseY;
    private int plane;
    private boolean instance;
    private boolean extended;
    private boolean checkedOuterTiles;

    @Override
    protected void shutDown()
    {
        overlays.remove(outline);
        clientThread.invoke(() ->
        {
            clear();
            if (registered)
            {
                callbacks.unregister(visuals);
                registered = false;
            }
        });
    }

    // Software rendering has no distances to compare, and it keeps the originals.
    boolean replacesTrees()
    {
        return scene != null && modelMode != TreeVisuals.Mode.LAYERED;
    }

    void forEachTree(BiConsumer<GameObject, RuneLiteObject> action)
    {
        active.forEach(action);
        farms.forEach(action);
    }

    // The game still draws the wood of these under the taller leaves.
    boolean keepsOriginal(GameObject tree)
    {
        Crown crown = trees.get(tree);
        return trees.containsKey(tree) && (crown == null || !crown.completeTree());
    }

    private void clear()
    {
        farms.clear();
        if (registered)
        {
            visuals.reset(client.getDrawCallbacks());
        }
        active.values().forEach(obj -> obj.setActive(false));
        active.clear();
        acaciaTops.clear();
        grounded.clear();
        trees.clear();
        models.clear();
        scene = null;
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() != GameState.LOGGED_IN)
        {
            clear();
        }
    }

    private void track(GameObject object)
    {
        if (object == null)
        {
            return;
        }
        int id = object.getId();
        if (instance && !SpiritTrees.isHouseTree(id))
        {
            return;
        }
        if (FarmModel.isPatch(id))
        {
            if (!instance && object.getPlane() == 0
                && object.getWorldView() == client.getTopLevelWorldView())
            {
                farms.track(object);
            }
            return;
        }
        // Keep both heights native on Ynysdail. Only the shorter variant
        // grows elsewhere. Check the tree's region even when viewed from sea.
        if (id == ObjectID.REGICIDE_TREE_LARGE && object.getWorldLocation().getRegionID() == YNYSDAIL_REGION)
        {
            return;
        }
        Crown crown = Crown.forObject(id);
        if ((crown != null || SpiritTrees.hasForms(id))
            && object.getPlane() <= plane && object.getWorldView() == client.getTopLevelWorldView()
            && (crown == null || crown.appliesTo(object)))
        {
            trees.put(object, crown);
        }
    }

    @Subscribe
    public void onGameObjectSpawned(GameObjectSpawned event)
    {
        if (scene != null)
        {
            track(event.getGameObject());
        }
    }

    @Subscribe
    public void onGameObjectDespawned(GameObjectDespawned event)
    {
        GameObject object = event.getGameObject();
        farms.despawn(object);
        grounded.remove(object);
        trees.remove(object);
        remove(object);
        if (!acaciaTops.isEmpty() && object != null && object.getId() == ObjectID.AVIUM_ACACIA_CANOPY_1)
        {
            for (Map.Entry<GameObject, GameObject> pair : acaciaTops.entrySet())
            {
                if (pair.getValue() == object)
                {
                    remove(pair.getKey());
                    break;
                }
            }
        }
    }

    private void remove(GameObject tree)
    {
        RuneLiteObject obj = active.remove(tree);
        if (obj != null)
        {
            visuals.restore(tree);
            GameObject top = acaciaTops.remove(tree);
            if (top != null)
            {
                visuals.restore(top);
            }
            obj.setActive(false);
        }
    }

    // The level is the player's floor, so trees below stay in view upstairs.
    static RuneLiteObject place(Client client, GameObject tree, LocalPoint location, int level,
                                int orientation, Model model, boolean sortLeaves)
    {
        RuneLiteObject obj = client.createRuneLiteObject();
        obj.setModel(model);
        obj.setLocation(location, level);
        obj.setZ(tree.getZ());
        obj.setOrientation(orientation);
        if (sortLeaves)
        {
            // HD detects transparency in leaf textures but can skip sorting
            // a model without per-face alpha. Keep normal depth testing.
            obj.setRenderMode(Renderable.RENDERMODE_SORTED);
        }
        obj.setActive(true);
        return obj;
    }

    private boolean sameArea(WorldView view)
    {
        return scene == view.getScene() && instance == view.isInstance()
            && baseX == view.getBaseX() && baseY == view.getBaseY();
    }

    // A new area or floor can appear long before the next game tick. Swap its
    // trees right away, so they don't start short and then jump to full height.
    @Subscribe
    public void onClientTick(ClientTick event)
    {
        WorldView view = client.getTopLevelWorldView();
        if (view != null && view.getScene() != null && client.getGameState() == GameState.LOGGED_IN
            && (plane != view.getPlane() || !sameArea(view)))
        {
            update();
        }
    }

    @Subscribe
    public void onGameTick(GameTick event)
    {
        update();
    }

    // On a boat the player's own position is relative to the deck.
    static LocalPoint position(WorldView view, Player player)
    {
        LocalPoint point = player.getLocalLocation();
        WorldView deck = player.getWorldView();
        if (point == null || deck == null || deck.isTopLevel())
        {
            return point;
        }
        WorldEntity boat = view.worldEntities().byIndex(deck.getId());
        return boat == null ? null : boat.transformToMainWorld(point);
    }

    // The trees on the ground stay the same when the player takes the stairs.
    private void changeFloor(int floor)
    {
        plane = floor;
        for (GameObject tree : trees.keySet().toArray(new GameObject[0]))
        {
            if (tree.getPlane() > floor)
            {
                remove(tree);
                trees.remove(tree);
            }
        }
        active.values().forEach(obj -> obj.setLevel(floor));
        farms.setLevel(floor);
    }

    private void scan(Tile[][][] tiles, int from)
    {
        for (int level = from; level <= plane && level < tiles.length; level++)
        {
            if (tiles[level] == null)
            {
                continue;
            }
            for (Tile[] row : tiles[level])
            {
                for (Tile tile : row)
                {
                    if (tile != null)
                    {
                        for (GameObject object : tile.getGameObjects())
                        {
                            track(object);
                        }
                    }
                }
            }
        }
    }

    private void update()
    {
        WorldView view = client.getTopLevelWorldView();
        Player player = client.getLocalPlayer();
        if (client.getGameState() != GameState.LOGGED_IN || view == null
            || player == null || view.getScene() == null)
        {
            if (scene != null)
            {
                clear();
            }
            return;
        }
        LocalPoint origin = position(view, player);
        if (origin == null)
        {
            return;
        }

        int firstNewFloor = plane + 1;
        boolean changed = !sameArea(view);
        if (changed)
        {
            clear();
            scene = view.getScene();
            plane = view.getPlane();
            instance = view.isInstance();
            baseX = view.getBaseX();
            baseY = view.getBaseY();
            firstNewFloor = 0;
        }
        else if (plane != view.getPlane())
        {
            changeFloor(view.getPlane());
        }

        DrawCallbacks renderer = registered ? client.getDrawCallbacks() : null;
        boolean hd = renderer != null && !(renderer instanceof GpuPlugin) && Autumn.hdActive(plugins);
        boolean hdZones = hd && config != null
            && !"true".equalsIgnoreCase(config.getConfiguration("hd", "legacyRenderer2"));
        TreeVisuals.Mode mode = registered ? visuals.begin(scene, renderer, hdZones) : TreeVisuals.Mode.LAYERED;
        boolean replace = mode != TreeVisuals.Mode.LAYERED;

        // Index loaded scenery once, including the outer zones on GPU and HD.
        // A distance change only filters that index. Multi-tile trees share an identity.
        boolean accelerated = replace || hd;
        boolean useOuterTiles = accelerated && !instance;
        if (useOuterTiles && !checkedOuterTiles)
        {
            firstNewFloor = 0;
        }
        if (firstNewFloor <= plane)
        {
            checkedOuterTiles = useOuterTiles;
            Tile[][][] tiles = useOuterTiles ? scene.getExtendedTiles() : null;
            extended = tiles != null && tiles.length > 0 && tiles[0] != null;
            scan(extended ? tiles : scene.getTiles(), firstNewFloor);
        }

        boolean fall = hd && Autumn.enabled(config);
        // GPU and HD both replace scenery. When only the renderer changes
        // between them, keep unaffected visuals such as paired acacias.
        if (fall != autumn || mode != modelMode)
        {
            boolean leavesOnly = fall == autumn && replace && modelMode != TreeVisuals.Mode.LAYERED;
            autumn = fall;
            modelMode = mode;
            trees.forEach((tree, kind) ->
            {
                if (!leavesOnly || (kind != null && kind.hasInnerLeaves()))
                {
                    remove(tree);
                }
            });
            grounded.clear();
            models.clear();
        }
        // The scene can retain the previous renderer's distance in software mode.
        int distance = accelerated ? scene.getDrawDistance() : -1;
        TreeRange range = new TreeRange(origin, distance, useOuterTiles && extended);
        farms.update(client, range, mode, plane);
        Set<Crown> pending = EnumSet.noneOf(Crown.class);
        trees.forEach((tree, fixed) ->
        {
            LocalPoint location = tree.getLocalLocation();
            RuneLiteObject existing = active.get(tree);
            // Software rendering paints one floor at a time.
            if (!range.contains(tree, existing != null) || (!replace && tree.getPlane() != plane))
            {
                if (existing != null)
                {
                    remove(tree);
                }
                return;
            }
            Crown kind = fixed != null ? fixed : SpiritTrees.currentCrown(client, tree.getId());
            // A second copy of a leaning palm leaves two distinct trunks.
            if (kind == null || (kind.isPalm() && !visuals.canReplace(tree)))
            {
                remove(tree);
                return;
            }
            GameObject top = null;
            if (kind == Crown.ACACIA)
            {
                // A second, lower canopy would be visible through the trunk
                // on renderers without replacement. Keep both native there.
                top = replace && visuals.canReplace(tree)
                    ? UpperCanopy.find(tree, ObjectID.AVIUM_ACACIA_CANOPY_1, Varlamore.CANOPY_RISE) : null;
                if (top == null || !visuals.canReplace(top))
                {
                    remove(tree);
                    return;
                }
                if (existing != null && top != acaciaTops.get(tree))
                {
                    remove(tree);
                    existing = null;
                }
            }
            if (existing != null)
            {
                if (!replace || existing.isActive())
                {
                    if (replace && kind.completeTree())
                    {
                        visuals.replace(tree);
                        if (top != null)
                        {
                            visuals.replace(top);
                        }
                    }
                    return;
                }
                remove(tree);
            }
            if (pending.contains(kind))
            {
                return;
            }
            int orientation = tree.getOrientation();
            int turn = (orientation >>> 9) & 3;
            Model model = grounded.get(tree);
            if (model == null)
            {
                Autumn palette = autumn ? Autumn.forTree(tree) : Autumn.NONE;
                Shared shared = models.computeIfAbsent(palette, p -> new EnumMap<>(Crown.class))
                    .computeIfAbsent(kind, k ->
                    {
                        ModelData mesh = k.assemble(client, palette, mode);
                        return mesh == null ? null : new Shared(mesh);
                    });
                if (shared == null)
                {
                    // Retry an unavailable shared model once per kind per tick.
                    pending.add(kind);
                    return;
                }
                if (kind.needsOwnModel(tree, turn, shared.mesh))
                {
                    // Missing ground at one tree must not block another placement.
                    model = kind.ground(shared.mesh, tree, turn);
                    if (model == null)
                    {
                        return;
                    }
                    grounded.put(tree, model);
                }
                else
                {
                    model = shared.directions[turn];
                    if (model == null)
                    {
                        model = kind.light(shared.mesh, turn);
                        shared.directions[turn] = model;
                    }
                }
            }
            if (model == null)
            {
                pending.add(kind);
                return;
            }

            RuneLiteObject obj = place(client, tree, location, plane, orientation, model,
                mode == TreeVisuals.Mode.HD && kind.needsLeafSorting());
            if (replace && !obj.isActive())
            {
                return;
            }
            active.put(tree, obj);
            if (replace && kind.completeTree())
            {
                visuals.replace(tree);
                if (top != null)
                {
                    acaciaTops.put(tree, top);
                    visuals.replace(top);
                }
            }
        });
        visuals.flush();
    }
}
