package com.yayufi.retree;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import net.runelite.api.*;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.*;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.hooks.DrawCallbacks;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;
import org.junit.Before;
import org.junit.Test;

import static com.yayufi.retree.CrownModels.build;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class RetreePluginTest
{
    private final Client client = mock(Client.class);
    private final RetreePlugin plugin = new RetreePlugin();
    private final WorldView view = mock(WorldView.class);
    private final Player player = mock(Player.class);
    private final Tile tile = mock(Tile.class);
    private final Scene scene = mock(Scene.class);
    private final ModelData source = mock(ModelData.class);
    private final ModelData copy = mock(ModelData.class, RETURNS_SELF);
    private final Model lit = mock(Model.class);
    private final LocalPoint home = new LocalPoint(3200, 3200, -1);
    private final List<RuneLiteObject> created = new ArrayList<>();
    private GameObject tree;

    private GameObject object(int id)
    {
        GameObject o = mock(GameObject.class);
        when(o.getId()).thenReturn(id);
        when(o.getWorldView()).thenReturn(view);
        when(o.getLocalLocation()).thenReturn(home);
        when(o.getZ()).thenReturn(-274);
        when(o.getOrientation()).thenReturn(512);
        return o;
    }

    @Before
    public void setup()
    {
        plugin.client = client;
        plugin.clientThread = mock(ClientThread.class);
        plugin.callbacks = new net.runelite.client.callback.RenderCallbackManager();
        plugin.overlays = mock(net.runelite.client.ui.overlay.OverlayManager.class);
        plugin.outline = mock(PlayerOutline.class);
        doAnswer(inv -> { inv.getArgument(0, Runnable.class).run(); return null; })
            .when(plugin.clientThread).invoke(any(Runnable.class));
        when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
        when(client.getTopLevelWorldView()).thenReturn(view);
        when(client.getLocalPlayer()).thenReturn(player);
        when(player.getLocalLocation()).thenReturn(home);
        when(view.getScene()).thenReturn(scene);
        when(scene.getTiles()).thenReturn(new Tile[][][]{{{tile, null, tile}}, {{null}}});
        tree = object(ObjectID.TREE);
        when(tile.getGameObjects()).thenReturn(new GameObject[]{tree, null});
        when(client.loadModelData(1570)).thenReturn(source);
        when(source.getVerticesCount()).thenReturn(90);
        when(source.getFaceCount()).thenReturn(110);
        when(source.shallowCopy()).thenReturn(copy);
        when(source.getVerticesX()).thenReturn(new float[90]);
        when(source.getVerticesY()).thenReturn(new float[90]);
        when(source.getVerticesZ()).thenReturn(new float[90]);
        when(source.getFaceColors()).thenReturn(new short[110]);
        when(copy.getFaceColors()).thenReturn(new short[110]);
        when(copy.getVerticesX()).thenReturn(new float[90]);
        float[] y = new float[90];
        y[1] = -290;
        when(copy.getVerticesY()).thenReturn(y);
        when(copy.getVerticesZ()).thenReturn(new float[90]);
        when(copy.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(lit);
        when(client.createRuneLiteObject()).thenAnswer(inv ->
        {
            RuneLiteObject result = mock(RuneLiteObject.class);
            created.add(result);
            return result;
        });
    }

    private void tick()
    {
        plugin.onGameTick(new GameTick());
    }

    private GameObject pine(int id, int x, int y)
    {
        GameObject pine = object(id);
        when(pine.getWorldLocation()).thenReturn(new WorldPoint(x, y, 0));
        return pine;
    }

    private void preparePine()
    {
        when(client.loadModelData(3944)).thenReturn(source);
        when(source.getVerticesCount()).thenReturn(178);
        when(source.getFaceCount()).thenReturn(242);
        when(copy.getVerticesX()).thenReturn(new float[178]);
        float[] y = new float[178];
        y[1] = -595;
        when(copy.getVerticesY()).thenReturn(y);
        when(copy.getVerticesZ()).thenReturn(new float[178]);
    }

    @Test
    public void ynysdailKeepsBothHeightsOfPinesNativeEvenAfterRespawn()
    {
        enableGpu();
        GameObject[] grove = {
            pine(ObjectID.REGICIDE_TREE_LARGE, 2216, 3475),
            pine(ObjectID.REGICIDE_TREE_LARGE, 2220, 3467),
            pine(ObjectID.REGICIDE_TREE_LARGE, 2226, 3470),
            pine(ObjectID.REGICIDE_TREE_LARGE2, 2214, 3470),
            pine(ObjectID.REGICIDE_TREE_LARGE2, 2221, 3477),
            pine(ObjectID.REGICIDE_TREE_LARGE2, 2223, 3471)
        };
        when(tile.getGameObjects()).thenReturn(grove);
        tick();
        tick();
        assertTrue(created.isEmpty());
        despawn(grove[4]);
        despawn(grove[1]);
        spawn(grove[1]);
        spawn(grove[4]);
        tick();
        for (GameObject pine : grove)
        {
            verify(pine, never()).getLocalLocation();
            assertTrue(plugin.callbacks.drawObject(scene, pine));
        }
        assertTrue(created.isEmpty());
        verify(client, never()).loadModelData(3944);
    }

    @Test
    public void samePineIdsOutsideYnysdailKeepTheirPreviousTreatment()
    {
        preparePine();
        GameObject shorter = pine(ObjectID.REGICIDE_TREE_LARGE, 2216, 3455);
        GameObject taller = pine(ObjectID.REGICIDE_TREE_LARGE2, 2216, 3454);
        when(tile.getGameObjects()).thenReturn(new GameObject[]{shorter, taller});
        tick();
        verify(shorter).getOrientation();
        verify(taller, never()).getLocalLocation();
        verify(copy, never()).scale(anyInt(), anyInt(), anyInt());
        assertEquals(595 * 1.18, -copy.getVerticesY()[1], .001);
        assertEquals(1, created.size());
    }

    private void spawn(GameObject obj)
    {
        GameObjectSpawned event = new GameObjectSpawned();
        event.setGameObject(obj);
        plugin.onGameObjectSpawned(event);
    }

    private void despawn(GameObject obj)
    {
        GameObjectDespawned event = new GameObjectDespawned();
        event.setGameObject(obj);
        plugin.onGameObjectDespawned(event);
    }

    private ObjectComposition form(int id)
    {
        ObjectComposition form = mock(ObjectComposition.class);
        when(form.getId()).thenReturn(id);
        return form;
    }

    private ObjectComposition parent(int id, int... variants)
    {
        ObjectComposition parent = form(id);
        when(parent.getImpostorIds()).thenReturn(variants);
        when(client.getObjectDefinition(id)).thenReturn(parent);
        return parent;
    }

    @Test
    public void midSessionAndRepeatedSpawnOnlyPlaceOneCrown()
    {
        tick();
        spawn(tree);
        tick();
        assertEquals(1, created.size());
        verify(scene).getTiles();
        RuneLiteObject crown = created.get(0);
        verify(crown).setModel(lit);
        verify(crown).setLocation(home, 0);
        verify(crown).setZ(-274);
        verify(crown).setOrientation(512);
        verify(crown).setActive(true);
        verify(tree, never()).getRenderable();
        verify(source).shallowCopy();
        verify(copy).cloneVertices();
        verify(copy).cloneColors();
        verify(source, never()).recolor(anyShort(), anyShort());
    }

    @Test
    public void onlyRegistersDecorativeScenery()
    {
        // Use the actual RuneLiteObject implementation with a simulated client.
        RuneLiteObject crown = new RuneLiteObject(client);
        doReturn(crown).when(client).createRuneLiteObject();
        tick();
        assertSame(lit, crown.getModel());
        assertEquals(home, crown.getLocation());
        verify(client).registerRuneLiteObject(crown);
        plugin.shutDown();
        verify(client).removeRuneLiteObject(crown);

        // The native tree supplies placement only. No mouse, menu, collision
        // or clickbox calls, and no removal or replacement in the scene.
        verify(tree, atLeastOnce()).getId();
        verify(tree, atLeastOnce()).getWorldView();
        verify(tree, atLeastOnce()).getPlane();
        verify(tree, atLeastOnce()).getLocalLocation();
        verify(tree).getSceneMinLocation();
        verify(tree).getZ();
        verify(tree).getOrientation();
        verify(scene).getTiles();
        verify(scene).getTileHeights();
        verify(client).getGameState();
        verify(client, atLeastOnce()).getDrawCallbacks();
        verify(client).getLocalPlayer();
        verify(client, atLeastOnce()).getTopLevelWorldView();
        verify(client).getWorldView(home.getWorldView());
        verify(client).loadModelData(1570);
        verify(client).createRuneLiteObject();
        verify(client).isRuneLiteObjectRegistered(crown);
        verifyNoMoreInteractions(tree, scene, client);
    }

    @Test
    public void rejectsOriginalModelInPlaceOfCopy()
    {
        when(source.shallowCopy()).thenReturn(source);
        tick();
        verify(source, never()).cloneVertices();
        assertTrue(created.isEmpty());
    }

    @Test
    public void sharedGeometryIsNeverReshaped()
    {
        float[] shared = {20, -12};
        float[] original = new float[90];
        System.arraycopy(shared, 0, original, 0, shared.length);
        when(source.getVerticesX()).thenReturn(original);
        when(copy.getVerticesX()).thenReturn(original);
        float[] before = original.clone();
        tick();
        assertArrayEquals(before, original, 0);
        assertTrue(created.isEmpty());
        verify(copy, never()).cloneColors();
    }

    @Test
    public void sharedColorsAreNeverRecolored()
    {
        short[] colors = source.getFaceColors();
        when(copy.getFaceColors()).thenReturn(colors);
        tick();
        verify(copy, never()).recolor(anyShort(), anyShort());
        assertTrue(created.isEmpty());
    }

    @Test
    public void autumnFoliageOnlyChangesTexturesOnTheCopy()
    {
        short[] textures = new short[110];
        when(source.getFaceTextures()).thenReturn(textures);
        when(copy.getFaceTextures()).thenReturn(textures.clone());
        assertSame(lit, build(Crown.forObject(ObjectID.TREE_AUTUMN01), client));
        verify(copy).cloneTextures();
        verify(copy).retexture((short) 8, (short) 211);
        verify(copy).retexture((short) 60, (short) 212);
        verify(source, never()).retexture(anyShort(), anyShort());
    }

    @Test
    public void excludesMissingAndSharedTextures()
    {
        Crown autumn = Crown.forObject(ObjectID.TREE_AUTUMN01);
        assertNull(build(autumn, client));
        verify(copy, never()).cloneTextures();
        short[] shared = new short[110];
        when(source.getFaceTextures()).thenReturn(shared);
        when(copy.getFaceTextures()).thenReturn(shared);
        assertNull(build(autumn, client));
        verify(copy, never()).retexture(anyShort(), anyShort());
        verify(source, never()).retexture(anyShort(), anyShort());
    }

    @Test
    public void sharedAppearanceUsesOneModelButSeparateObjects()
    {
        GameObject other = object(ObjectID.NEWBIETREE);
        when(tile.getGameObjects()).thenReturn(new GameObject[]{tree, other});
        tick();
        assertEquals(2, created.size());
        verify(client).loadModelData(1570);
        verify(created.get(0)).setModel(lit);
        verify(created.get(1)).setModel(lit);
    }

    @Test
    public void sameTreeCachesOneLightingDirectionPerQuarterTurn()
    {
        when(tile.getGameObjects()).thenReturn(new GameObject[0]);
        tick();
        int[] x = {-50, 50, 50, -50};
        int[] z = {-50, -50, 50, 50};
        Model[] models = new Model[4];
        for (int i = 0; i < 4; i++)
        {
            models[i] = mock(Model.class);
            when(copy.light(79, 1268, x[i], -10, z[i])).thenReturn(models[i]);
        }
        for (int i = 0; i < 8; i++)
        {
            int turn = i % 4;
            GameObject next = object(ObjectID.TREE);
            when(next.getOrientation()).thenReturn(turn * 512);
            spawn(next);
            tick();
            verify(created.get(i)).setOrientation(turn * 512);
            verify(created.get(i)).setModel(models[turn]);
            despawn(next);
        }
        verify(client).loadModelData(1570);
        verify(copy, times(4)).light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
    }

    @Test
    public void incompleteGeometryIsSkipped()
    {
        when(copy.getVerticesZ()).thenReturn(new float[89]);
        tick();
        assertTrue(created.isEmpty());
    }

    @Test
    public void choppingAndRegrowth()
    {
        tick();
        despawn(tree);
        verify(created.get(0)).setActive(false);
        spawn(object(ObjectID.TREESTUMP));
        tick();
        assertEquals(1, created.size());
        spawn(object(ObjectID.TREE));
        tick();
        assertEquals(2, created.size());
        verify(client).loadModelData(1570);
    }

    @Test
    public void ignoresUnrelatedObjectsAndOtherWorlds()
    {
        GameObject foreign = object(ObjectID.TREE);
        when(foreign.getWorldView()).thenReturn(mock(WorldView.class));
        GameObject[] objects = new GameObject[]{foreign, object(ObjectID.DEADTREE1), object(ObjectID.TREESTUMP)};
        when(tile.getGameObjects()).thenReturn(objects);
        tick();
        assertTrue(created.isEmpty());
        verify(client, never()).loadModelData(anyInt());
    }

    @Test
    public void ordinaryTreesStillDisappearWhenEnteringAnInstance()
    {
        tick();
        when(view.isInstance()).thenReturn(true);
        tick();
        verify(created.get(0)).setActive(false);
        when(view.isInstance()).thenReturn(false);
        tick();
        assertEquals(2, created.size());
    }

    @Test
    public void instancesOnlyAcceptPlainHouseSpiritTreesWithOrWithoutARing()
    {
        when(view.isInstance()).thenReturn(true);
        GameObject[] others = {tree, object(ObjectID.SPIRITTREE_SMALL), object(ObjectID.SPIRITTREE_SMALL_2OPS),
            object(ObjectID.FARMING_SPIRIT_TREE_PATCH_1), object(ObjectID.POH_FAIRY_RING),
            object(ObjectID.XMAS20_POH_SPIRIT_TREE), object(ObjectID.XMAS20_POH_SPIRIT_RING),
            object(ObjectID.LEAGUE_5_POH_SPIRIT_TREE), object(ObjectID.LEAGUE_5_POH_SPIRIT_RING)};
        when(tile.getGameObjects()).thenReturn(others);
        tick();
        verify(client, never()).loadModelData(anyInt());

        int[] variants = {ObjectID.POH_SPIRIT_TREE, ObjectID.POH_SPIRIT_RING};
        for (int id : variants)
        {
            GameObject variant = object(id);
            spawn(variant);
            tick();
            despawn(variant);
        }
        tick();
        verify(client, never()).getObjectDefinition(anyInt());
        verify(client, times(2)).loadModelData(32107);
        verify(client, times(2)).loadModelData(anyInt());
    }

    @Test
    public void rotatedHouseTreesOnlyLightTheFoliageWithoutRecoloring()
    {
        when(view.isInstance()).thenReturn(true);
        prepareSpiritModel(32107, 288);
        GameObject ringTree = object(ObjectID.POH_SPIRIT_RING);
        when(ringTree.getOrientation()).thenReturn(1536);
        when(tile.getGameObjects()).thenReturn(new GameObject[]{tree, ringTree});
        tick();
        tick();
        assertEquals(1, created.size());
        verify(created.get(0)).setOrientation(1536);
        verify(created.get(0)).setActive(true);
        verify(ringTree, never()).getRenderable();

        despawn(ringTree);
        verify(created.get(0)).setActive(false);
        spawn(object(ObjectID.POH_SPIRIT_TREE));
        tick();
        assertEquals(2, created.size());
        verify(created.get(1)).setOrientation(512);
        verify(client).loadModelData(anyInt());
        verify(client).loadModelData(32107);
        verify(copy).light(64, 768, -50, -10, 50);
        verify(copy).light(64, 768, 50, -10, -50);
        verify(copy, never()).cloneColors();
        verify(copy, never()).recolor(anyShort(), anyShort());
        verify(source, never()).recolor(anyShort(), anyShort());
        plugin.shutDown();
        verify(created.get(1)).setActive(false);
    }

    private void prepareSpiritModel(int id, int vertices)
    {
        when(client.loadModelData(id)).thenReturn(source);
        when(source.getVerticesCount()).thenReturn(vertices);
        when(source.getFaceCount()).thenReturn(477);
        when(copy.getFaceCount()).thenReturn(477);
        when(copy.getVerticesX()).thenReturn(new float[vertices]);
        when(copy.getVerticesZ()).thenReturn(new float[vertices]);
        float[] y = new float[vertices];
        y[0] = -270;
        when(copy.getVerticesY()).thenReturn(y);
        short[] textures = new short[477];
        Arrays.fill(textures, (short) -1);
        Arrays.fill(textures, 0, 42, (short) 8);
        when(copy.getFaceTextures()).thenReturn(textures);
        // Leaf triangles use vertices 0–2, wood uses a disjoint set 3–5.
        int[][] indices = new int[3][477];
        for (int i = 0; i < 3; i++)
        {
            Arrays.fill(indices[i], 0, 42, i);
            Arrays.fill(indices[i], 42, 477, i + 3);
        }
        when(copy.getFaceIndices1()).thenReturn(indices[0]);
        when(copy.getFaceIndices2()).thenReturn(indices[1]);
        when(copy.getFaceIndices3()).thenReturn(indices[2]);
    }

    @Test
    public void aPatchLosesItsDecorationWithoutNeedingADespawn()
    {
        prepareSpiritModel(8110, 290);
        int id = ObjectID.FARMING_SPIRIT_TREE_PATCH_1;
        GameObject[] objects = {object(id)};
        when(tile.getGameObjects()).thenReturn(objects);
        ObjectComposition patch = parent(id, ObjectID.SPIRIT_TREE_FULLYGROWN, ObjectID.SPIRIT_TREE_STUMP);
        doReturn(form(ObjectID.SPIRIT_TREE_FULLYGROWN), form(ObjectID.SPIRIT_TREE_FULLYGROWN),
            form(ObjectID.SPIRIT_TREE_STUMP), form(ObjectID.SPIRIT_TREE_FULLYGROWN), null)
            .when(patch).getImpostor();
        tick();
        tick();
        assertEquals(1, created.size());
        verify(created.get(0)).setActive(true);
        tick();
        verify(created.get(0)).setActive(false);
        tick();
        assertEquals(2, created.size());
        verify(created.get(1)).setActive(true);
        tick();
        verify(created.get(1)).setActive(false);
        verify(client).loadModelData(8110);
        verify(client, never()).loadModelData(7768);
    }

    @Test
    public void onlyChecksNearbySpiritParentsAndStopsAtDespawn()
    {
        GameObject small = object(ObjectID.SPIRITTREE_SMALL);
        GameObject prif = object(ObjectID.SPIRITTREE_PRIF);
        GameObject[] objects = {small, prif, object(ObjectID.ENT), object(ObjectID.STRONGHOLD_ENT),
            object(ObjectID.POG_SPIRIT_TREE_MULTI), object(ObjectID.POG_SPIRIT_TREE_ALIVE_STATIC)};
        when(tile.getGameObjects()).thenReturn(objects);
        ObjectComposition normal = parent(small.getId(), ObjectID.SPIRITTREE_SMALL_1OP, ObjectID.SPIRITTREE_SMALL_2OPS);
        ObjectComposition elven = parent(prif.getId(), ObjectID.SPIRITTREE_PRIF_1OP, ObjectID.SPIRITTREE_PRIF_2OPS);
        doReturn(form(ObjectID.SPIRITTREE_SMALL_1OP), form(ObjectID.SPIRITTREE_SMALL_2OPS)).when(normal).getImpostor();
        doReturn(form(ObjectID.SPIRITTREE_PRIF_1OP), form(ObjectID.SPIRITTREE_PRIF_2OPS)).when(elven).getImpostor();
        when(player.getLocalLocation()).thenReturn(home.dx(45 * 128));
        tick();
        verify(client, never()).getObjectDefinition(anyInt());
        when(player.getLocalLocation()).thenReturn(home);
        tick();
        tick();
        despawn(small);
        despawn(prif);
        tick();
        verify(client, times(4)).getObjectDefinition(anyInt());
        verify(client, times(2)).loadModelData(8110);
        verify(client, times(2)).loadModelData(37872);
        verify(client, times(4)).loadModelData(anyInt());
    }

    @Test
    public void spiritParentRejectsMissingAndUnexpectedForms()
    {
        int id = ObjectID.SPIRITTREE_SMALL;
        GameObject[] objects = {object(id)};
        when(tile.getGameObjects()).thenReturn(objects);
        tick();
        ObjectComposition noForms = form(id);
        when(client.getObjectDefinition(id)).thenReturn(noForms);
        tick();
        verify(noForms, never()).getImpostor();
        ObjectComposition parent = parent(id, ObjectID.SPIRITTREE_SMALL_1OP, ObjectID.SPIRITTREE_SMALL_2OPS);
        doReturn(null, form(ObjectID.SPIRIT_TREE_STUMP), form(ObjectID.TREE), form(ObjectID.POH_SPIRIT_TREE))
            .when(parent).getImpostor();
        for (int i = 0; i < 4; i++)
        {
            tick();
        }
        verify(client, never()).loadModelData(anyInt());
    }

    @Test
    public void allFiveFarmPatchesOnlyAcceptTheTwoHealthyMatureForms()
    {
        int[] patches = {ObjectID.FARMING_SPIRIT_TREE_PATCH_1, ObjectID.FARMING_SPIRIT_TREE_PATCH_2,
            ObjectID.FARMING_SPIRIT_TREE_PATCH_3, ObjectID.FARMING_SPIRIT_TREE_PATCH_4,
            ObjectID.FARMING_SPIRIT_TREE_PATCH_5};
        for (int id : patches)
        {
            ObjectComposition patch = parent(id, ObjectID.SPIRIT_TREE_CLAIMXP, ObjectID.SPIRIT_TREE_FULLYGROWN);
            for (int state : new int[]{ObjectID.SPIRIT_TREE_SEEDLING, ObjectID.SPIRIT_TREE_DISEASED_FULLGROWN,
                ObjectID.SPIRIT_TREE_DEAD_FULLYGROWN, ObjectID.SPIRIT_TREE_STUMP, ObjectID.SPIRITTREE_SMALL_2OPS})
            {
                doReturn(form(state)).when(patch).getImpostor();
                assertNull(SpiritTrees.currentCrown(client, id));
            }
            for (int state : new int[]{ObjectID.SPIRIT_TREE_CLAIMXP, ObjectID.SPIRIT_TREE_FULLYGROWN})
            {
                doReturn(form(state)).when(patch).getImpostor();
                assertNotNull(SpiritTrees.currentCrown(client, id));
            }
        }
    }

    @Test
    public void missingModelsRetryOncePerKindPerTick()
    {
        when(client.loadModelData(1570)).thenReturn(null, source);
        GameObject[] objects = new GameObject[]{tree, object(ObjectID.TREE)};
        when(tile.getGameObjects()).thenReturn(objects);
        tick();
        assertTrue(created.isEmpty());
        verify(client).loadModelData(1570);
        tick();
        assertEquals(2, created.size());
        verify(client, times(2)).loadModelData(1570);
    }

    @Test
    public void changedGeometryIsSkipped()
    {
        when(source.getFaceCount()).thenReturn(109);
        tick();
        verify(source, never()).shallowCopy();
        assertTrue(created.isEmpty());
    }

    @Test
    public void movingOutOfRangeThenBack()
    {
        tick();
        when(player.getLocalLocation()).thenReturn(home.dx(45 * 128));
        tick();
        verify(created.get(0)).setActive(false);
        when(player.getLocalLocation()).thenReturn(home);
        tick();
        assertEquals(2, created.size());
        verify(scene).getTiles();
    }

    @Test
    public void regionRebaseAndPlaneChange()
    {
        tick();
        when(view.getBaseX()).thenReturn(64);
        tick();
        verify(created.get(0)).setActive(false);
        when(view.getPlane()).thenReturn(1);
        tick();
        verify(created.get(1)).setActive(false);
        assertEquals(2, created.size());
    }

    @Test
    public void logoutAndShutdown()
    {
        tick();
        GameStateChanged change = new GameStateChanged();
        change.setGameState(GameState.LOGIN_SCREEN);
        plugin.onGameStateChanged(change);
        verify(created.get(0)).setActive(false);
        tick();
        plugin.shutDown();
        verify(created.get(1)).setActive(false);
    }

    @Test
    public void variantsAndBark()
    {
        assertSame(Crown.TREE, Crown.forObject(ObjectID.TREE));
        assertSame(Crown.LIGHT, Crown.forObject(ObjectID.LIGHTTREE));
        assertSame(Crown.ROUND, Crown.forObject(ObjectID.TREE2));
        assertSame(Crown.SMALL, Crown.forObject(ObjectID.TREE3));
        assertSame(Crown.ROUND_LIGHT, Crown.forObject(ObjectID.LIGHTTREE2));
        assertSame(Crown.OAK, Crown.forObject(ObjectID.OAKTREE));
        assertSame(lit, build(Crown.LIGHT, client));
        verify(copy).recolor((short) 3470, (short) 5029);
    }

    @Test
    public void smallTreeRespectsOriginalSize()
    {
        when(client.loadModelData(1637)).thenReturn(source);
        when(source.getVerticesCount()).thenReturn(118);
        when(source.getFaceCount()).thenReturn(128);
        float[] y = new float[118];
        y[0] = -372;
        when(copy.getVerticesX()).thenReturn(new float[118]);
        when(copy.getVerticesY()).thenReturn(y);
        when(copy.getVerticesZ()).thenReturn(new float[118]);
        assertSame(lit, build(Crown.SMALL, client));
        verify(copy).scale(100, 100, 100);
        verify(copy, never()).recolor(anyShort(), anyShort());
    }

    @Test
    public void fullHeightClassicTreeWidensFromTheGroundUp()
    {
        float[] x = {20,100,10};
        float[] y = {0,-160,-372};
        float[] z = {-40,-50,0};
        assertTrue(Growth.CLASSIC.shape(x, y, z, 3));
        assertEquals(-372 * 1.68, y[2], 0.001);
        assertEquals(0, y[0], 0);
        assertTrue(y[1] > -372 && y[1] < -160);
        assertTrue(x[0] > 20 && x[1] > 100 && z[1] < -50);
        assertFalse(Growth.CLASSIC.shape(x, new float[3], z, 3));
    }

    private net.runelite.client.plugins.gpu.GpuPlugin enableGpu()
    {
        plugin.startUp();
        verify(plugin.overlays).add(plugin.outline);
        var gpu = mock(net.runelite.client.plugins.gpu.GpuPlugin.class);
        when(client.getDrawCallbacks()).thenReturn(gpu);
        when(tree.getSceneMinLocation()).thenReturn(new Point(25, 30));
        doAnswer(inv ->
        {
            RuneLiteObject result = mock(RuneLiteObject.class);
            when(result.isActive()).thenReturn(true);
            created.add(result);
            return result;
        }).when(client).createRuneLiteObject();
        return gpu;
    }

    @Test
    public void gpuOnlySkipsARegisteredReplacementAndRestoresOnShutdown()
    {
        var gpu = enableGpu();
        tick();
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        assertTrue(plugin.callbacks.drawObject(mock(Scene.class), tree));
        assertTrue(plugin.callbacks.drawObject(scene, object(ObjectID.TREE)));
        verify(gpu).invalidateZone(scene, 8, 8);
        plugin.shutDown();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        verify(gpu, times(2)).invalidateZone(scene, 8, 8);
        verify(created.get(0)).setActive(false);
    }

    @Test
    public void missingReplacementNeverHidesTheOriginal()
    {
        var gpu = enableGpu();
        when(client.loadModelData(1570)).thenReturn(null);
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        when(client.loadModelData(1570)).thenReturn(source);
        doReturn(mock(RuneLiteObject.class)).when(client).createRuneLiteObject();
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        verify(gpu, never()).invalidateZone(any(), anyInt(), anyInt());
    }

    @Test
    public void gpuRestoresTreesAtRangeBoundaryAndOnRendererChange()
    {
        var gpu = enableGpu();
        tick();
        when(player.getLocalLocation()).thenReturn(home.dx(25 * 128));
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        when(player.getLocalLocation()).thenReturn(home);
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        verify(gpu, times(3)).invalidateZone(scene, 8, 8);
        when(client.getDrawCallbacks()).thenReturn(null);
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
    }

    @Test
    public void gpuFollowsLiveDrawDistanceAndIncludesDiagonalTrees()
    {
        var gpu = enableGpu();
        when(tree.getLocalLocation()).thenReturn(home.plus(54 * 128, 54 * 128));
        when(tree.getSceneMinLocation()).thenReturn(new Point(79, 79));
        when(scene.getDrawDistance()).thenReturn(32, 50, 50, 32, 50);
        tick();
        assertTrue(created.isEmpty());
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        tick();
        assertEquals(1, created.size());
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        verify(created.get(0)).setActive(false);
        tick();
        assertEquals(2, created.size());
        verify(gpu, times(3)).invalidateZone(scene, 14, 14);
        verify(scene).getExtendedTiles();
        verify(scene).getTiles();
        verify(scene, never()).setDrawDistance(anyInt());
        verify(client).loadModelData(1570);
    }

    @Test
    public void tinyStepsAtTheBoundaryDoNotContinuallyRefreshTheZone()
    {
        var gpu = enableGpu();
        when(scene.getDrawDistance()).thenReturn(50);
        // The tree stands on tile 25, in the zone of tiles 24 to 31.
        for (int tiles : new int[]{62, 61, 62, 63, 61, 63})
        {
            when(player.getLocalLocation()).thenReturn(home.dx(tiles * 128));
            tick();
        }
        assertEquals(1, created.size());
        verify(gpu).invalidateZone(scene, 8, 8);
        when(player.getLocalLocation()).thenReturn(home.dx(64 * 128));
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        when(player.getLocalLocation()).thenReturn(home.dx(62 * 128));
        tick();
        assertEquals(1, created.size());
        verify(gpu, times(2)).invalidateZone(scene, 8, 8);
    }

    @Test
    public void treesStayTallFromUpstairsAndOnlyChangeTheirLevel()
    {
        var gpu = enableGpu();
        when(scene.getTiles()).thenReturn(new Tile[][][]{{{tile}}, {{null}}, {{null}}});
        tick();
        assertEquals(1, created.size());
        verify(created.get(0)).setLocation(home, 0);
        when(view.getPlane()).thenReturn(2);
        plugin.onClientTick(new ClientTick());
        tick();
        assertEquals(1, created.size());
        verify(created.get(0)).setLevel(2);
        verify(created.get(0), never()).setActive(false);
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        when(view.getPlane()).thenReturn(0);
        tick();
        verify(created.get(0)).setLevel(0);
        verify(gpu).invalidateZone(scene, 8, 8);
    }

    @Test
    public void enteringAnAreaUpstairsAlsoFindsTheTreesOutside()
    {
        enableGpu();
        when(view.getPlane()).thenReturn(1);
        tick();
        assertEquals(1, created.size());
        verify(created.get(0)).setLocation(home, 1);
        verify(created.get(0)).setZ(-274);
        assertFalse(plugin.callbacks.drawObject(scene, tree));
    }

    @Test
    public void treesOnAHigherFloorAppearAndLeaveWithThePlayer()
    {
        enableGpu();
        GameObject roofTree = object(ObjectID.TREE2);
        when(roofTree.getPlane()).thenReturn(1);
        when(roofTree.getSceneMinLocation()).thenReturn(new Point(25, 25));
        Tile roof = mock(Tile.class);
        when(roof.getGameObjects()).thenReturn(new GameObject[]{roofTree});
        when(scene.getTiles()).thenReturn(new Tile[][][]{{{tile}}, {{roof}}});
        ModelData round = mesh(1637, 118, 128);
        when(client.loadModelData(1637).getFaceColors()).thenReturn(new short[128]);
        when(round.getFaceColors()).thenReturn(new short[128]);
        when(round.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(lit);
        tick();
        assertEquals(1, created.size());
        when(view.getPlane()).thenReturn(1);
        tick();
        assertEquals(2, created.size());
        assertFalse(plugin.callbacks.drawObject(scene, roofTree));
        when(view.getPlane()).thenReturn(0);
        tick();
        verify(created.get(1)).setActive(false);
        verify(created.get(0), never()).setActive(false);
        assertTrue(plugin.callbacks.drawObject(scene, roofTree));
        assertFalse(plugin.callbacks.drawObject(scene, tree));
    }

    @Test
    public void softwareRenderingOnlyDrawsTheCurrentFloor()
    {
        when(view.getPlane()).thenReturn(1);
        tick();
        assertTrue(created.isEmpty());
        when(view.getPlane()).thenReturn(0);
        tick();
        assertEquals(1, created.size());
    }

    @Test
    public void treesAshoreStayTallFromTheDeckOfABoat()
    {
        enableGpu();
        when(scene.getDrawDistance()).thenReturn(50);
        LocalPoint deckSpot = new LocalPoint(300, 300, 7);
        WorldView deck = mock(WorldView.class);
        when(deck.getId()).thenReturn(7);
        when(player.getWorldView()).thenReturn(deck);
        when(player.getLocalLocation()).thenReturn(deckSpot);
        IndexedObjectSet<WorldEntity> boats = mock(IndexedObjectSet.class);
        doReturn(boats).when(view).worldEntities();
        tick();
        assertTrue(created.isEmpty());
        WorldEntity boat = mock(WorldEntity.class);
        when(boats.byIndex(7)).thenReturn(boat);
        when(boat.transformToMainWorld(deckSpot)).thenReturn(home.dx(20 * 128));
        tick();
        assertEquals(1, created.size());
        when(boat.transformToMainWorld(deckSpot)).thenReturn(home.dx(90 * 128));
        tick();
        verify(created.get(0)).setActive(false);
    }

    @Test
    public void aNewAreaDoesNotWaitForTheGameTick()
    {
        enableGpu();
        plugin.onClientTick(new ClientTick());
        assertEquals(1, created.size());
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        // Nothing to do on the many client ticks after that.
        clearInvocations(client, scene);
        plugin.onClientTick(new ClientTick());
        verify(client, never()).getLocalPlayer();
        verifyNoInteractions(scene);
        when(view.getBaseX()).thenReturn(64);
        plugin.onClientTick(new ClientTick());
        assertEquals(2, created.size());
        verify(created.get(0)).setActive(false);
        when(client.getGameState()).thenReturn(GameState.LOADING);
        when(view.getBaseX()).thenReturn(128);
        plugin.onClientTick(new ClientTick());
        assertEquals(2, created.size());
    }

    @Test
    public void ordinaryTreesShareOneModelOnLevelGroundAndFitTheirOwnOnASlope()
    {
        enableGpu();
        when(scene.getDrawDistance()).thenReturn(50);
        int[][][] heights = new int[1][105][105];
        for (int[] row : heights[0])
        {
            Arrays.fill(row, -274);
        }
        heights[0][36][25] = -200;
        when(view.getTileHeights()).thenReturn(heights);
        copy.getVerticesZ()[2] = 100;
        GameObject second = object(ObjectID.TREE);
        GameObject slope = object(ObjectID.TREE);
        when(slope.getLocalLocation()).thenReturn(home.dx(10 * 128));
        when(tile.getGameObjects()).thenReturn(new GameObject[]{tree, second, slope});
        when(copy.getVerticesCount()).thenReturn(90);
        List<ModelData> copies = new ArrayList<>();
        // The first copy is the shared mesh, taken from the game's own model.
        copyForSlopes(copy, copies);
        tick();
        assertEquals(3, created.size());
        verify(copy).light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
        assertEquals(1, copies.size());
        assertTrue(copies.get(0).getVerticesY()[2] > 20);
        assertEquals(0, copy.getVerticesY()[2], 0);
        verify(client).loadModelData(1570);
    }

    @Test
    public void walkingSwapsAWholeZoneOfTreesAtOnce()
    {
        var gpu = enableGpu();
        when(scene.getDrawDistance()).thenReturn(50);
        GameObject[] row = new GameObject[8];
        for (int i = 0; i < 8; i++)
        {
            row[i] = object(ObjectID.TREE);
            when(row[i].getLocalLocation()).thenReturn(new LocalPoint((24 + i) * 128 + 128, 3200, -1));
            when(row[i].getSceneMinLocation()).thenReturn(new Point(24 + i, 24));
        }
        when(tile.getGameObjects()).thenReturn(row);
        for (int x = 100; x > 80; x--)
        {
            when(player.getLocalLocation()).thenReturn(new LocalPoint(x * 128 + 64, 3200, -1));
            tick();
            assertTrue(created.isEmpty() || created.size() == 8);
        }
        assertEquals(8, created.size());
        verify(gpu).invalidateZone(scene, 8, 8);
    }

    @Test
    public void softwareIgnoresStaleDistanceAfterGpuAndCoversWhatTheGameDraws()
    {
        var gpu = enableGpu();
        when(scene.getDrawDistance()).thenReturn(50);
        when(player.getLocalLocation()).thenReturn(home.dy(45 * 128));
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        when(client.getDrawCallbacks()).thenReturn(null);
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        verify(created.get(0)).setActive(false);
        assertEquals(1, created.size());
        when(player.getLocalLocation()).thenReturn(home.plus(25 * 128, 25 * 128));
        tick();
        assertEquals(2, created.size());
        verify(scene).getDrawDistance();
        when(client.getDrawCallbacks()).thenReturn(gpu);
        tick();
        verify(created.get(1)).setActive(false);
        assertFalse(plugin.callbacks.drawObject(scene, tree));
    }

    // Plugins like Visibility Enhancer put callbacks of their own in front of the renderer's.
    private DrawCallbacks putLayerInFrontOf(Plugin graphics)
    {
        DrawCallbacks layer = mock(DrawCallbacks.class);
        when(client.getDrawCallbacks()).thenReturn(layer);
        Plugin inactive = mock(Plugin.class);
        when(inactive.getName()).thenReturn("117 HD");
        plugin.plugins = mock(PluginManager.class);
        when(plugin.plugins.getPlugins()).thenReturn(List.of(mock(Plugin.class), inactive, graphics));
        when(plugin.plugins.isPluginActive(graphics)).thenReturn(true);
        return layer;
    }

    private Plugin hubPlugin(String name)
    {
        Plugin result = mock(Plugin.class);
        when(result.getName()).thenReturn(name);
        return result;
    }

    @Test
    public void gpuBehindAnotherPluginsLayerStillReplacesTreesAtItsWholeDistance()
    {
        DrawCallbacks layer = putLayerInFrontOf(enableGpu());
        when(scene.getDrawDistance()).thenReturn(184);
        when(player.getLocalLocation()).thenReturn(home.dy(70 * 128));
        tick();
        assertEquals(1, created.size());
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        verify(layer).invalidateZone(scene, 8, 8);
    }

    @Test
    public void layersComingAndGoingDoNotRefreshTheScenery()
    {
        var gpu = enableGpu();
        tick();
        verify(gpu).invalidateZone(scene, 8, 8);
        DrawCallbacks layer = putLayerInFrontOf(gpu);
        tick();
        when(client.getDrawCallbacks()).thenReturn(gpu);
        tick();
        assertEquals(1, created.size());
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        verify(gpu).invalidateZone(scene, 8, 8);
        verify(layer, never()).invalidateZone(any(), anyInt(), anyInt());

        // The layer is the one in charge when the tree is felled.
        when(client.getDrawCallbacks()).thenReturn(layer);
        tick();
        despawn(tree);
        tick();
        verify(layer).invalidateZone(scene, 8, 8);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
    }

    @Test
    public void hubVersionsOfTheGpuPluginReplaceTreesToo()
    {
        enableGpu();
        when(scene.getDrawDistance()).thenReturn(50);
        when(player.getLocalLocation()).thenReturn(home.dy(45 * 128));
        for (String name : new String[]{"GPU (experimental)", "Region Locker GPU"})
        {
            DrawCallbacks renderer = putLayerInFrontOf(hubPlugin(name));
            tick();
            assertFalse(plugin.callbacks.drawObject(scene, tree));
            verify(renderer, atLeastOnce()).invalidateZone(scene, 8, 8);
        }
        assertEquals(1, created.size());
    }

    @Test
    public void otherRenderersKeepTheOriginalsAndCoverTheirWholeDrawDistance()
    {
        enableGpu();
        DrawCallbacks renderer = putLayerInFrontOf(hubPlugin("GPU (legacy)"));
        when(scene.getDrawDistance()).thenReturn(50);
        when(player.getLocalLocation()).thenReturn(home.dy(45 * 128));
        tick();
        assertEquals(1, created.size());
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        verify(scene).getExtendedTiles();
        verify(renderer, never()).invalidateZone(any(), anyInt(), anyInt());
    }

    @Test
    public void quicklySwitchingOffAndOnKeepsReplacingTrees()
    {
        enableGpu();
        tick();
        // The game thread only gets to the cleanup after the plugin has started again.
        List<Runnable> waiting = new ArrayList<>();
        doAnswer(i -> waiting.add(i.getArgument(0))).when(plugin.clientThread).invoke(any(Runnable.class));
        plugin.shutDown();
        plugin.startUp();
        waiting.forEach(Runnable::run);
        verify(created.get(0)).setActive(false);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        tick();
        assertEquals(2, created.size());
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        plugin.shutDown();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
    }

    @Test
    public void bothHdRenderersFollowDistanceAndOnlyCurrentHdHidesOriginals()
    {
        enableGpu();
        switchToHD();
        when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn("WINTER");
        when(player.getLocalLocation()).thenReturn(home.dy(43 * 128));
        when(scene.getDrawDistance()).thenReturn(50, 28, 50, 28);
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        verify(created.get(0)).setActive(false);
        when(plugin.config.getConfiguration("hd", "legacyRenderer2")).thenReturn("true");
        tick();
        assertEquals(2, created.size());
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        tick();
        verify(created.get(1)).setActive(false);
        verify(scene, never()).setDrawDistance(anyInt());
    }

    @Test
    public void expandedSceneryIsFoundWhenGpuStartsAndRestoredOnChopping()
    {
        var gpu = enableGpu();
        when(client.getDrawCallbacks()).thenReturn(null);
        when(scene.getDrawDistance()).thenReturn(50);
        when(scene.getTiles()).thenReturn(new Tile[1][104][104]);
        tick();
        assertTrue(created.isEmpty());
        when(client.getDrawCallbacks()).thenReturn(gpu);
        LocalPoint west = home.dx(-37 * 128);
        when(tree.getLocalLocation()).thenReturn(west);
        when(tree.getSceneMinLocation()).thenReturn(new Point(-12, 25));
        Tile[][][] tiles = new Tile[1][184][184];
        tiles[0][28][65] = tiles[0][28][66] = tile;
        when(scene.getExtendedTiles()).thenReturn(tiles);
        tick();
        tick();
        assertEquals(1, created.size());
        verify(created.get(0)).setLocation(west, 0);
        verify(created.get(0)).setZ(-274);
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        verify(gpu).invalidateZone(scene, 3, 8);
        despawn(tree);
        tick();
        verify(created.get(0)).setActive(false);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        verify(gpu, times(2)).invalidateZone(scene, 3, 8);
        verify(scene).getExtendedTiles();
    }

    @Test
    public void extendedFarmOakNeedsMatchingUpperTileAndRestoresBothParts()
    {
        enableGpu();
        patch(ObjectID.FARMING_TREE_PATCH_4, ObjectID.OAK_TREE_FULLYGROWN_1);
        mesh(8041, 116, 203);
        mesh(7768, 4, 2);
        mesh(8043, 84, 84);
        GameObject top = object(ObjectID.FARMING_TREE_PATCH_4_CANOPY);
        when(top.getPlane()).thenReturn(1);
        for (GameObject part : new GameObject[]{tree, top})
        {
            when(part.getLocalLocation()).thenReturn(home.dy(-35 * 128));
            when(part.getSceneMinLocation()).thenReturn(new Point(24, -11));
        }
        ObjectComposition upper = parent(top.getId(), ObjectID.OAK_TREE_FULLYGROWN_TOP);
        doReturn(form(ObjectID.OAK_TREE_FULLYGROWN_TOP)).when(upper).getImpostor();
        Tile upperTile = mock(Tile.class);
        when(upperTile.getGameObjects()).thenReturn(new GameObject[]{top});
        Tile[][][] tiles = new Tile[2][184][184];
        tiles[0][65][30] = tile;
        tiles[1][65][30] = upperTile;
        byte[][][] flags = new byte[2][184][184];
        when(scene.getExtendedTiles()).thenReturn(tiles);
        when(scene.getExtendedTileSettings()).thenReturn(flags);
        when(scene.getDrawDistance()).thenReturn(50, 50, 20);
        tick();
        assertTrue(created.isEmpty());
        flags[1][65][30] = Constants.TILE_FLAG_VIS_BELOW;
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        assertFalse(plugin.callbacks.drawObject(scene, top));
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        assertTrue(plugin.callbacks.drawObject(scene, top));
        verify(created.get(0)).setActive(false);
    }

    @Test
    public void extendedCoordinatesCannotWrapAroundOrCrossWorldViews()
    {
        TreeRange full = new TreeRange(home, Integer.MAX_VALUE, true);
        assertTrue(full.contains(new LocalPoint(-40 * 128, 144 * 128 - 1, -1), null, false));
        assertFalse(full.contains(new LocalPoint(-40 * 128 - 1, 0, -1), null, false));
        assertFalse(full.contains(new LocalPoint(0, 144 * 128, -1), null, true));
        assertFalse(full.contains(new LocalPoint(3200, 3200, 2), null, false));
        assertFalse(full.contains(null, null, false));
        assertFalse(new TreeRange(home, 184, false).contains(new LocalPoint(-1, 0, -1), null, false));
    }

    @Test
    public void veryShortDrawDistanceDoesNotBringBackTheSoftwareRadius()
    {
        enableGpu();
        when(scene.getDrawDistance()).thenReturn(0, 5, 0);
        when(tree.getLocalLocation()).thenReturn(home.dy(9 * 128));
        when(tree.getSceneMinLocation()).thenReturn(new Point(24, 33));
        tick();
        assertTrue(created.isEmpty());
        tick();
        assertEquals(1, created.size());
        tick();
        verify(created.get(0)).setActive(false);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
    }

    @Test
    public void nearbyTreesShareOneZoneRefreshAndChoppingReleasesOnlyOne()
    {
        var gpu = enableGpu();
        GameObject next = object(ObjectID.TREE);
        when(next.getSceneMinLocation()).thenReturn(new Point(26, 29));
        when(tile.getGameObjects()).thenReturn(new GameObject[]{tree, next});
        tick();
        verify(gpu).invalidateZone(scene, 8, 8);
        despawn(tree);
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        assertFalse(plugin.callbacks.drawObject(scene, next));
        verify(gpu, times(2)).invalidateZone(scene, 8, 8);
    }

    @Test
    public void preservesNativeWoodAndSecondaryMeshes()
    {
        assertTrue(Crown.TREE.completeTree());
        assertTrue(Crown.OAK.completeTree());
        assertFalse(Crown.HOUSE_SPIRIT.completeTree());
        assertFalse(Crown.SPIRIT_PRIF.completeTree());
        assertFalse(Crown.TREE_MANGROVE01_DEFAULT01.completeTree());
        assertFalse(Crown.PINE.completeTree());
        assertFalse(Crown.DARKWOOD_TREE_DEFAULT02.completeTree());
    }

    // The copy made for a single tree on a slope has its own vertices.
    private ModelData slopeCopy(ModelData shared)
    {
        ModelData own = mock(ModelData.class, RETURNS_SELF);
        int count = shared.getVerticesCount();
        float[] x = shared.getVerticesX().clone(), y = shared.getVerticesY().clone();
        float[] z = shared.getVerticesZ().clone();
        when(own.getVerticesCount()).thenReturn(count);
        when(own.getVerticesX()).thenReturn(x);
        when(own.getVerticesY()).thenReturn(y);
        when(own.getVerticesZ()).thenReturn(z);
        when(own.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(mock(Model.class));
        return own;
    }

    private void copyForSlopes(ModelData shared, List<ModelData> copies)
    {
        when(shared.shallowCopy()).thenAnswer(inv ->
        {
            ModelData own = slopeCopy(shared);
            copies.add(own);
            return own;
        });
    }

    private ModelData mesh(int id, int vertices, int faces)
    {
        ModelData original = mock(ModelData.class);
        ModelData detached = mock(ModelData.class, RETURNS_SELF);
        when(client.loadModelData(id)).thenReturn(original);
        when(original.getVerticesCount()).thenReturn(vertices);
        when(original.getFaceCount()).thenReturn(faces);
        when(original.shallowCopy()).thenReturn(detached);
        when(detached.getVerticesX()).thenReturn(new float[vertices]);
        float[] heights = new float[vertices];
        heights[0] = id == 7767 || id == 7768 ? 0 : -100;
        when(detached.getVerticesY()).thenReturn(heights);
        when(detached.getVerticesZ()).thenReturn(new float[vertices]);
        return detached;
    }

    private ObjectComposition patch(int parent, int child)
    {
        tree = object(parent);
        when(tree.getSceneMinLocation()).thenReturn(new Point(24, 24));
        when(tile.getGameObjects()).thenReturn(new GameObject[]{tree, null});
        ObjectComposition base = parent(parent, child);
        doReturn(form(child)).when(base).getImpostor();
        when(client.mergeModels(any(ModelData[].class), anyInt())).thenReturn(copy);
        return base;
    }

    @Test
    public void harvestingAndRegrowthFollowTheSamePatchWithoutMovingTheSoil()
    {
        enableGpu();
        ObjectComposition apple = patch(ObjectID.FARMING_FRUIT_TREE_PATCH_2, ObjectID.APPLE_TREE_CLAIM_XP);
        ModelData trunk = mesh(7921, 181, 307);
        ModelData dirt = mesh(7767, 4, 2);
        ModelData[] fruit = new ModelData[7];
        for (int i = 1; i <= 6; i++)
        {
            fruit[i] = mesh(7922 + i, 42 * i, 62 * i);
        }
        tick();
        for (int n = 6; n >= 0; n--)
        {
            doReturn(form(ObjectID.APPLE_TREE_FULLYGROWN + n)).when(apple).getImpostor();
            tick();
            tick();
            assertEquals(7 - n, created.size());
            assertFalse(plugin.callbacks.drawObject(scene, tree));
            if (n > 0)
            {
                verify(fruit[n]).scale(168, 179, 168);
            }
        }
        verify(dirt, never()).scale(anyInt(), anyInt(), anyInt());
        verify(trunk, times(7)).scale(168, 179, 168);
        verify(client, times(6)).mergeModels(any(ModelData[].class), eq(3));
        verify(client).mergeModels(any(ModelData[].class), eq(2));
        doReturn(form(ObjectID.APPLE_TREE_FRUIT_1)).when(apple).getImpostor();
        tick();
        assertEquals(8, created.size());
        for (int i = 0; i < 7; i++)
        {
            verify(created.get(i)).setActive(false);
        }
        verify(created.get(7), never()).setActive(false);
        plugin.shutDown();
        verify(created.get(7)).setActive(false);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
    }

    @Test
    public void missingFruitDuringHarvestShowsTheNativeCropUntilLoaded()
    {
        enableGpu();
        ObjectComposition banana = patch(ObjectID.FARMING_FRUIT_TREE_PATCH_1, ObjectID.BANANA_TREE_CLAIM_XP);
        mesh(7935, 285, 339);
        mesh(7767, 4, 2);
        mesh(7941, 60, 96);
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        doReturn(form(ObjectID.BANANA_TREE_FRUIT_5)).when(banana).getImpostor();
        tick();
        verify(created.get(0)).setActive(false);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        mesh(7940, 50, 80);
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        doReturn(form(ObjectID.BANANA_TREE_FULLYGROWN_DISEASED)).when(banana).getImpostor();
        tick();
        verify(created.get(1)).setActive(false);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        verify(tree, never()).getRenderable();
    }

    @Test
    public void teakRespectsStumpsRegrowthDistanceAndRemoval()
    {
        enableGpu();
        ObjectComposition teak = patch(ObjectID.FARMING_HARDWOOD_TREE_PATCH_3, ObjectID.TEAK_TREE_FULLYGROWN);
        mesh(33229, 341, 337);
        mesh(7768, 4, 2);
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        doReturn(form(ObjectID.TEAK_TREE_STUMP)).when(teak).getImpostor();
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        doReturn(form(ObjectID.TEAK_TREE_FULLYGROWN)).when(teak).getImpostor();
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        when(player.getLocalLocation()).thenReturn(home.dx(25 * 128));
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        when(player.getLocalLocation()).thenReturn(home);
        tick();
        despawn(tree);
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        assertEquals(3, created.size());
        created.forEach(obj -> verify(obj).setActive(false));
    }

    @Test
    public void bothPartsOfAnOakMustBePresentAndRestoredTogether()
    {
        enableGpu();
        patch(ObjectID.FARMING_TREE_PATCH_4, ObjectID.OAK_TREE_FULLYGROWN_1);
        mesh(8041, 116, 203);
        mesh(7768, 4, 2);
        GameObject top = object(ObjectID.FARMING_TREE_PATCH_4_CANOPY);
        when(top.getPlane()).thenReturn(1);
        when(top.getSceneMinLocation()).thenReturn(new Point(22, 22));
        ObjectComposition upper = parent(top.getId(), ObjectID.OAK_TREE_FULLYGROWN_TOP);
        doReturn(form(ObjectID.OAK_TREE_FULLYGROWN_TOP)).when(upper).getImpostor();
        Tile upperTile = mock(Tile.class);
        when(upperTile.getGameObjects()).thenReturn(new GameObject[]{top});
        Tile[][][] tiles = new Tile[2][26][26];
        tiles[0][25][25] = tile;
        tiles[1][25][25] = upperTile;
        when(scene.getTiles()).thenReturn(tiles);
        byte[][][] flags = new byte[2][26][26];
        when(view.getTileSettings()).thenReturn(flags);
        tick();
        assertTrue(created.isEmpty());
        flags[1][25][25] = Constants.TILE_FLAG_VIS_BELOW;
        tick();
        assertTrue(created.isEmpty());
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        assertTrue(plugin.callbacks.drawObject(scene, top));
        mesh(8043, 84, 84);
        when(top.getZ()).thenReturn(-250);
        tick();
        assertTrue(created.isEmpty());
        when(top.getZ()).thenReturn(-274);
        tick();
        assertEquals(1, created.size());
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        assertFalse(plugin.callbacks.drawObject(scene, top));
        when(upperTile.getGameObjects()).thenReturn(new GameObject[0]);
        despawn(top);
        tick();
        verify(created.get(0)).setActive(false);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        assertTrue(plugin.callbacks.drawObject(scene, top));
    }

    private DrawCallbacks switchToHD()
    {
        DrawCallbacks hdRenderer = mock(DrawCallbacks.class);
        when(client.getDrawCallbacks()).thenReturn(hdRenderer);
        plugin.plugins = mock(PluginManager.class);
        Plugin hd = mock(Plugin.class);
        when(hd.getName()).thenReturn("117 HD");
        when(plugin.plugins.getPlugins()).thenReturn(List.of(hd));
        when(plugin.plugins.isPluginActive(hd)).thenReturn(true);
        plugin.config = mock(ConfigManager.class);
        return hdRenderer;
    }

    @Test
    public void farmedTreesRebuildTheirLeavesWhenGpuAndHdSwap()
    {
        var gpu = enableGpu();
        patch(ObjectID.FARMING_TREE_PATCH_4, ObjectID.WILLOW_TREE_FULLYGROWN_1);
        ModelData willow = mesh(8137, 206, 291);
        mesh(7768, 4, 2);
        tick();
        switchToHD();
        when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn("SUMMER");
        tick();
        tick();
        verify(created.get(0)).setActive(false);
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        when(client.getDrawCallbacks()).thenReturn(gpu);
        tick();
        verify(created.get(1)).setActive(false);
        assertEquals(3, created.size());
        verify(willow, times(3)).scale(160, 160, 160);
        assertFalse(plugin.callbacks.drawObject(scene, tree));
    }

    @Test
    public void legacyAndSoftwareNeverDoubleUpFruit()
    {
        enableGpu();
        patch(ObjectID.FARMING_FRUIT_TREE_PATCH_3, ObjectID.APPLE_TREE_FRUIT_1);
        mesh(7921, 181, 307);
        mesh(7767, 4, 2);
        mesh(7923, 42, 62);
        DrawCallbacks hd = switchToHD();
        when(plugin.config.getConfiguration("hd", "legacyRenderer2")).thenReturn("true");
        tick();
        assertTrue(created.isEmpty());
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        when(plugin.config.getConfiguration("hd", "legacyRenderer2")).thenReturn("false");
        tick();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        verify(hd).invalidateZone(scene, 8, 8);
        when(client.getDrawCallbacks()).thenReturn(null);
        tick();
        verify(created.get(0)).setActive(false);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
    }

    @Test
    public void hdSeasonSwitchRebuildsColoredCopiesAndLeavesTheGameTexturesAlone()
    {
        enableGpu();
        DrawCallbacks hd = switchToHD();
        when(source.getFaceTextures()).thenReturn(Arrays.copyOf(new short[]{8, 60}, 110));
        when(copy.getFaceTextures()).thenReturn(Arrays.copyOf(new short[]{8, 60}, 110));
        when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn("SUMMER");
        tick();
        verify(copy, never()).cloneTextures();
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn("AUTUMN");
        tick();
        tick();
        assertEquals(2, created.size());
        verify(created.get(0)).setActive(false);
        verify(copy).cloneTextures();
        verify(copy).retexture((short) 8, (short) 213);
        verify(copy).retexture((short) 60, (short) 214);
        when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn("WINTER");
        tick();
        verify(created.get(1)).setActive(false);
        assertEquals(3, created.size());
        verify(copy).cloneTextures();
        verify(source, never()).retexture(anyShort(), anyShort());
        plugin.shutDown();
        verify(hd, atLeastOnce()).invalidateZone(scene, 8, 8);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
    }

    @Test
    public void onlyTreesWithOverlappingLeavesRequestExtraLeafSorting()
    {
        List<Integer> variants = List.of(ObjectID.TREE, ObjectID.NEWBIETREE, ObjectID.LIGHTTREE,
            ObjectID.TREE5, ObjectID.TUT2_TREE, ObjectID.TUT2_TREE_NOOP, ObjectID.ZEP_TREE,
            ObjectID.TREE_AUTUMN01, ObjectID.TREE_AUTUMN02,
            ObjectID.TREE2, ObjectID.NEWBIETREE2, ObjectID.LIGHTTREE2, ObjectID.TREE3,
            ObjectID.TREE_NORMAL_DEFAULT01, ObjectID.TUT2_TREE2, ObjectID.TUT2_TREE2_NOOP,
            ObjectID.GIM_TREE, ObjectID.ZEP_TREE2, ObjectID.ZEP_TREE3, ObjectID.LEPRECHAUNTREE,
            ObjectID.TREE2_AUTUMN01, ObjectID.TREE2_AUTUMN02,
            ObjectID.OAKTREE, ObjectID.NEWBIEOAKTREE, ObjectID.OAKTREE_NOOP, ObjectID.TREE_OAK_DEFAULT01,
            ObjectID.TUT2_OAK, ObjectID.TUT2_OAK_NOOP, ObjectID.GIM_OAKTREE,
            ObjectID.WILLOW_TREE2, ObjectID.WILLOW_TREE3, ObjectID.WILLOW_TREE4,
            ObjectID.MAPLETREE, ObjectID.MISC_DUMMY_MAPLETREE, ObjectID.IRONWOOD_TREE, ObjectID.ROSEWOOD_TREE,
            ObjectID.XMAS24_TREE01_SNOW01, ObjectID.XMAS24_TREE02_SNOW01, ObjectID.XMAS24_OAKTREE01_SNOW01);
        for (int id = 0; id <= 65535; id++)
        {
            Crown kind = Crown.forObject(id);
            assertEquals("Scenery " + id, variants.contains(id), kind != null && kind.needsLeafSorting());
        }
    }

    @Test
    public void hdSortsTheForkedTreeBeforeRegistrationInAllSeasons()
    {
        enableGpu();
        switchToHD();
        when(source.getFaceTextures()).thenReturn(Arrays.copyOf(new short[]{8, 60}, 110));
        when(copy.getFaceTextures()).thenReturn(Arrays.copyOf(new short[]{8, 60}, 110));
        for (String season : List.of("WINTER", "AUTUMN", "SUMMER"))
        {
            when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn(season);
            tick();
            RuneLiteObject obj = created.get(created.size() - 1);
            var order = inOrder(obj);
            order.verify(obj).setRenderMode(Renderable.RENDERMODE_SORTED);
            order.verify(obj).setActive(true);
            assertFalse(plugin.callbacks.drawObject(scene, tree));
        }
        assertEquals(3, created.size());
    }

    @Test
    public void switchingBetweenGpuAndCurrentHdRebuildsTheModelWithoutASeasonChange()
    {
        var gpu = enableGpu();
        var registered = new HashSet<RuneLiteObject>();
        doAnswer(inv ->
        {
            RuneLiteObject obj = new RuneLiteObject(client);
            created.add(obj);
            return obj;
        }).when(client).createRuneLiteObject();
        when(client.isRuneLiteObjectRegistered(any())).thenAnswer(i -> registered.contains(i.getArgument(0)));
        doAnswer(i -> registered.add(i.getArgument(0))).when(client).registerRuneLiteObject(any());
        doAnswer(i -> registered.remove(i.getArgument(0))).when(client).removeRuneLiteObject(any());
        tick();
        assertEquals(Renderable.RENDERMODE_DEFAULT, created.get(0).getRenderMode());
        switchToHD();
        when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn("WINTER");
        tick();
        assertEquals(Renderable.RENDERMODE_SORTED, created.get(1).getRenderMode());
        when(client.getDrawCallbacks()).thenReturn(gpu);
        tick();
        assertEquals(3, created.size());
        assertEquals(Renderable.RENDERMODE_DEFAULT, created.get(2).getRenderMode());
        assertEquals(1, registered.size());
        verify(client).removeRuneLiteObject(created.get(0));
        verify(client).removeRuneLiteObject(created.get(1));
        verify(client, times(3)).loadModelData(1570);
        assertSame(lit, created.get(2).getModel());
        assertEquals(home, created.get(2).getLocation());
    }

    @Test
    public void legacyAndSoftwareDropDepthTestedCopiesUntilTheRendererReturns()
    {
        var gpu = enableGpu();
        switchToHD();
        when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn("WINTER");
        tick();
        verify(created.get(0)).setRenderMode(Renderable.RENDERMODE_SORTED);
        when(plugin.config.getConfiguration("hd", "legacyRenderer2")).thenReturn("true");
        tick();
        verify(created.get(0)).setActive(false);
        verify(created.get(1), never()).setRenderMode(Renderable.RENDERMODE_SORTED);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        when(plugin.config.getConfiguration("hd", "legacyRenderer2")).thenReturn("false");
        tick();
        verify(created.get(1)).setActive(false);
        verify(created.get(2)).setRenderMode(Renderable.RENDERMODE_SORTED);
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        when(client.getDrawCallbacks()).thenReturn(null);
        tick();
        verify(created.get(2)).setActive(false);
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        when(client.getDrawCallbacks()).thenReturn(gpu);
        tick();
        verify(created.get(3)).setActive(false);
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        assertEquals(5, created.size());
        verify(client, times(5)).loadModelData(1570);
    }

    @Test
    public void hdSortsTheRoundTreeAndUsesOnlyItsGoldenLeavesInAutumn()
    {
        enableGpu();
        switchToHD();
        when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn("AUTUMN");
        GameObject round = object(ObjectID.TREE2);
        when(round.getSceneMinLocation()).thenReturn(new Point(25, 25));
        when(tile.getGameObjects()).thenReturn(new GameObject[]{round});
        ModelData leaves = mesh(1637, 118, 128);
        ModelData original = client.loadModelData(1637);
        when(original.getFaceColors()).thenReturn(new short[128]);
        when(original.getFaceTextures()).thenReturn(new short[128]);
        when(leaves.getFaceColors()).thenReturn(new short[128]);
        when(leaves.getFaceTextures()).thenReturn(new short[128]);
        when(leaves.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(lit);
        tick();
        verify(leaves).retexture((short) 8, (short) 30);
        verify(leaves).retexture((short) 60, (short) 30);
        verify(original, never()).retexture(anyShort(), anyShort());
        verify(created.get(0)).setRenderMode(Renderable.RENDERMODE_SORTED);
        assertFalse(plugin.callbacks.drawObject(scene, round));
    }

    @Test
    public void hdSortsOakLeavesBeforeActivatingTheTree()
    {
        enableGpu();
        switchToHD();
        when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn("WINTER");
        GameObject oak = object(ObjectID.OAKTREE);
        when(oak.getSceneMinLocation()).thenReturn(new Point(25, 25));
        when(tile.getGameObjects()).thenReturn(new GameObject[]{oak});
        ModelData oakMesh = mesh(1571, 100, 114);
        when(client.loadModelData(1571).getFaceColors()).thenReturn(new short[114]);
        when(oakMesh.getFaceColors()).thenReturn(new short[114]);
        when(oakMesh.light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt())).thenReturn(lit);
        tick();
        tick();
        assertEquals(1, created.size());
        var order = inOrder(created.get(0));
        order.verify(created.get(0)).setRenderMode(Renderable.RENDERMODE_SORTED);
        order.verify(created.get(0)).setActive(true);
        assertFalse(plugin.callbacks.drawObject(scene, oak));
    }

    @Test
    public void leaningPalmsNeedReplacementAndPreserveTheInteractableOriginal()
    {
        when(tree.getId()).thenReturn(ObjectID.TT_PALM_1);
        when(tree.getOrientation()).thenReturn(768);
        when(tree.getZ()).thenReturn(0);
        when(view.getTileHeights()).thenReturn(new int[1][105][105]);
        ModelData palm = mesh(58683, 1179, 1570);
        when(palm.getVerticesCount()).thenReturn(1179);
        List<ModelData> copies = new ArrayList<>();
        copyForSlopes(palm, copies);
        tick();
        assertTrue(created.isEmpty());
        enableGpu();
        tick();
        tick();
        assertEquals(1, created.size());
        verify(created.get(0)).setOrientation(768);
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        assertEquals(1, copies.size());
        verify(copies.get(0)).light(eq(ModelData.DEFAULT_AMBIENT + 10), eq(ModelData.DEFAULT_CONTRAST + 375),
            anyInt(), anyInt(), anyInt());
        verify(tree, never()).getRenderable();
        verify(tree, never()).getClickbox();
        verify(scene, never()).removeGameObject(any());
        despawn(tree);
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        verify(created.get(0)).setActive(false);
    }

    @Test
    public void magicTreesStayNativeUntilTheLocalGroundIsLoaded()
    {
        enableGpu();
        when(tree.getId()).thenReturn(ObjectID.MAGICTREE);
        when(tree.getWorldLocation()).thenReturn(new WorldPoint(1384, 3340, 0));
        when(tree.getZ()).thenReturn(0);
        ModelData magic = mesh(7978, 309, 537);
        when(client.loadModelData(7978).getFaceTextures()).thenReturn(new short[537]);
        when(magic.getVerticesCount()).thenReturn(309);
        when(magic.getFaceTextures()).thenReturn(new short[537]);
        magic.getVerticesY()[0] = -450;
        List<ModelData> copies = new ArrayList<>();
        copyForSlopes(magic, copies);
        tick();
        assertTrue(created.isEmpty());
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        int[][][] heights = new int[1][105][105];
        heights[0][25][25] = 16;
        when(view.getTileHeights()).thenReturn(heights);
        tick();
        assertEquals(1, created.size());
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        assertEquals(16 + 24, copies.get(1).getVerticesY()[57], .001f);
        assertEquals(-594, copies.get(1).getVerticesY()[0], .001f);
        assertEquals(0, magic.getVerticesY()[57], 0);
        verify(tree, never()).getClickbox();
    }

    @Test
    public void savannahOakStaysNativeAcrossChoppingAndRegrowth()
    {
        enableGpu();
        when(tree.getId()).thenReturn(ObjectID.AVIUM_OAK_1);
        when(tree.getWorldLocation()).thenReturn(new WorldPoint(1610, 3055, 0));
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        despawn(tree);
        GameObject stump = object(ObjectID.AVIUM_OAK_1_STUMP);
        spawn(stump);
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, stump));
        despawn(stump);
        spawn(tree);
        tick();
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        assertTrue(created.isEmpty());
        verify(client, never()).loadModelData(1571);
        verify(tree, never()).getRenderable();
        verify(tree, never()).getClickbox();
        verify(scene, never()).removeGameObject(any());
    }

    @Test
    public void onlyLocalDecorativeRedwoodsReceiveAVisual()
    {
        enableGpu();
        when(tree.getId()).thenReturn(ObjectID.TREE_REDWOOD_DEFAULT03);
        when(tree.getWorldLocation()).thenReturn(new WorldPoint(1453, 3316, 0));
        GameObject otherArea = object(ObjectID.TREE_REDWOOD_DEFAULT03);
        when(otherArea.getWorldLocation()).thenReturn(new WorldPoint(1580, 3500, 0));
        GameObject cuttable = object(ObjectID.REDWOODTREE_L);
        GameObject farmed = object(ObjectID.REDWOOD_TREE_FULLYGROWN_0_5);
        when(tile.getGameObjects()).thenReturn(new GameObject[]{tree, otherArea, cuttable, farmed});
        when(view.getTileHeights()).thenReturn(new int[1][105][105]);
        when(tree.getZ()).thenReturn(0);
        ModelData redwood = mesh(36721, 1887, 2976);
        when(redwood.getVerticesCount()).thenReturn(1887);
        copyForSlopes(redwood, new ArrayList<>());
        tick();
        assertEquals(1, created.size());
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        assertTrue(plugin.callbacks.drawObject(scene, otherArea));
        assertTrue(plugin.callbacks.drawObject(scene, cuttable));
        assertTrue(plugin.callbacks.drawObject(scene, farmed));
        verify(tree, never()).getRenderable();
        verify(tree, never()).getClickbox();
        verify(scene, never()).removeGameObject(any());
    }

    @Test
    public void identicalRedwoodsUseTheirOwnSlopesAndReuseOnlyTheirOwnCopy()
    {
        enableGpu();
        when(scene.getDrawDistance()).thenReturn(40);
        when(tree.getId()).thenReturn(ObjectID.TREE_REDWOOD_DEFAULT01);
        when(tree.getWorldLocation()).thenReturn(new WorldPoint(1384, 3340, 0));
        GameObject second = object(ObjectID.TREE_REDWOOD_DEFAULT01);
        when(second.getWorldLocation()).thenReturn(new WorldPoint(1394, 3340, 0));
        when(second.getLocalLocation()).thenReturn(home.dx(10 * 128));
        when(second.getSceneMinLocation()).thenReturn(new Point(33, 23));
        when(tile.getGameObjects()).thenReturn(new GameObject[]{tree, second});
        int[][][] heights = new int[1][105][105];
        for (int[] row : heights[0])
        {
            Arrays.fill(row, -274);
        }
        // Both face turn 1. A vertex on the model's +Z side samples east.
        heights[0][26][25] = -210;
        heights[0][36][25] = -338;
        when(view.getTileHeights()).thenReturn(heights);
        ModelData redwood = mesh(36721, 1887, 2976);
        when(redwood.getVerticesCount()).thenReturn(1887);
        redwood.getVerticesZ()[1] = 102.4f; // 128 after growth, with native scale stubbed here
        List<ModelData> copies = new ArrayList<>();
        copyForSlopes(redwood, copies);
        tick();
        tick();
        assertEquals(2, created.size());
        assertEquals(2, copies.size());
        float firstY = copies.get(0).getVerticesY()[1], secondY = copies.get(1).getVerticesY()[1];
        assertEquals(64 + 24, Math.max(firstY, secondY), .001f);
        assertEquals(-64 + 24, Math.min(firstY, secondY), .001f);
        when(player.getLocalLocation()).thenReturn(home.dy(60 * 128));
        tick();
        when(player.getLocalLocation()).thenReturn(home);
        tick();
        assertEquals(4, created.size());
        assertEquals(2, copies.size());
        verify(client).loadModelData(36721);
        assertEquals(0, redwood.getVerticesY()[1], 0);
        for (RuneLiteObject obj : created)
        {
            verify(obj).setZ(-274);
        }
    }

    @Test
    public void missingGroundKeepsTheNativeRedwoodVisibleUntilTheSceneIsReady()
    {
        enableGpu();
        when(tree.getId()).thenReturn(ObjectID.TREE_REDWOOD_DEFAULT02);
        when(tree.getWorldLocation()).thenReturn(new WorldPoint(1324, 3453, 0));
        ModelData redwood = mesh(36721, 1887, 2976);
        when(redwood.getVerticesCount()).thenReturn(1887);
        List<ModelData> copies = new ArrayList<>();
        copyForSlopes(redwood, copies);
        tick();
        assertTrue(created.isEmpty());
        assertTrue(plugin.callbacks.drawObject(scene, tree));
        when(scene.getTileHeights()).thenReturn(new int[1][185][185]);
        when(tree.getZ()).thenReturn(0);
        tick();
        assertEquals(1, created.size());
        assertFalse(plugin.callbacks.drawObject(scene, tree));
        verify(copies.get(copies.size() - 1)).light(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
        verify(client).loadModelData(36721);
    }

    private GameObject acacia(LocalPoint center)
    {
        enableGpu();
        tree = object(ObjectID.AVIUM_ACACIA_1);
        when(tree.getWorldLocation()).thenReturn(new WorldPoint(1553, 3013, 0));
        GameObject top = object(ObjectID.AVIUM_ACACIA_CANOPY_1);
        when(top.getPlane()).thenReturn(1);
        when(top.getZ()).thenReturn(-274 - 240);
        int x = center.getSceneX();
        int y = center.getSceneY();
        when(tree.getLocalLocation()).thenReturn(center);
        when(top.getLocalLocation()).thenReturn(center);
        when(tree.getSceneMinLocation()).thenReturn(new Point(x, y));
        when(top.getSceneMinLocation()).thenReturn(new Point(x - 3, y - 3));
        if (!center.isInScene())
        {
            x += TreeRange.OFFSET;
            y += TreeRange.OFFSET;
        }
        Tile[][][] tiles = new Tile[2][x + 1][y + 1];
        tiles[0][x][y] = tile;
        tiles[1][x][y] = mock(Tile.class);
        when(tile.getGameObjects()).thenReturn(new GameObject[]{tree});
        when(tiles[1][x][y].getGameObjects()).thenReturn(new GameObject[]{null, top});
        byte[][][] flags = new byte[2][x + 1][y + 1];
        flags[1][x][y] = Constants.TILE_FLAG_VIS_BELOW;
        if (center.isInScene())
        {
            when(scene.getTiles()).thenReturn(tiles);
            when(view.getTileSettings()).thenReturn(flags);
        }
        else
        {
            when(scene.getExtendedTiles()).thenReturn(tiles);
            when(scene.getExtendedTileSettings()).thenReturn(flags);
        }
        ModelData wood = mesh(52425, 47, 79);
        ModelData leaves = mesh(52429, 394, 377);
        VarlamoreTest.acaciaEdges(wood, leaves);
        when(client.loadModelData(52425).getFaceColors()).thenReturn(new short[79]);
        when(wood.getFaceColors()).thenReturn(new short[79]);
        when(client.loadModelData(52429).getFaceColors()).thenReturn(new short[377]);
        when(leaves.getFaceColors()).thenReturn(new short[377]);
        when(client.loadModelData(52429).getFaceTextures()).thenReturn(new short[377]);
        when(leaves.getFaceTextures()).thenReturn(new short[377]);
        when(client.mergeModels(new ModelData[]{wood, leaves}, 2)).thenReturn(copy);
        when(copy.getFaceCount()).thenReturn(456);
        return top;
    }

    private void assertNativeAcacia(GameObject top, boolean visible)
    {
        assertEquals(visible, plugin.callbacks.drawObject(scene, tree));
        assertEquals(visible, plugin.callbacks.drawObject(scene, top));
    }

    @Test
    public void theElegantTreeGrowsOnlyWithItsUpperHalf()
    {
        GameObject top = acacia(home);
        when(tree.getId()).thenReturn(ObjectID.FAI_VARROCK_COURTYARD_TREE_BASE);
        when(tree.getWorldLocation()).thenReturn(new WorldPoint(3213, 3482, 0));
        ModelData wood = colored(25862, 279, 409);
        ModelData leaves = colored(25861, 378, 642);
        when(client.mergeModels(new ModelData[]{wood, leaves}, 2)).thenReturn(copy);
        when(copy.getFaceCount()).thenReturn(409 + 642);
        tick();
        assertTrue(created.isEmpty());
        assertNativeAcacia(top, true);
        when(top.getId()).thenReturn(ObjectID.FAI_VARROCK_COURTYARD_TREE_TOP);
        tick();
        assertEquals(1, created.size());
        assertNativeAcacia(top, false);
        assertEquals(-120, wood.getVerticesY()[0], .001f);
        assertEquals(-340 * 1.2f, leaves.getVerticesY()[0], .001f);
        Tile upper = scene.getTiles()[1][25][25];
        when(upper.getGameObjects()).thenReturn(new GameObject[0]);
        despawn(top);
        verify(created.get(0)).setActive(false);
        tick();
        assertNativeAcacia(top, true);
    }

    private ModelData colored(int id, int vertices, int faces)
    {
        ModelData data = mesh(id, vertices, faces);
        when(client.loadModelData(id).getFaceColors()).thenReturn(new short[faces]);
        when(data.getFaceColors()).thenReturn(new short[faces]);
        return data;
    }

    @Test
    public void acaciaReplacesAndRestoresBothObjectsTogether()
    {
        GameObject top = acacia(home);
        tick();
        tick();
        assertEquals(1, created.size());
        verify(created.get(0)).setLocation(home, 0);
        verify(created.get(0)).setZ(-274);
        verify(created.get(0)).setOrientation(512);
        verify(created.get(0)).setModel(lit);
        assertNativeAcacia(top, false);
        Tile upper = scene.getTiles()[1][25][25];
        when(upper.getGameObjects()).thenReturn(new GameObject[0]);
        despawn(top);
        verify(created.get(0)).setActive(false);
        tick();
        assertNativeAcacia(top, true);
        when(upper.getGameObjects()).thenReturn(new GameObject[]{top});
        spawn(top);
        tick();
        assertNativeAcacia(top, false);
        despawn(tree);
        tick();
        verify(created.get(1)).setActive(false);
        assertNativeAcacia(top, true);
    }

    @Test
    public void acaciaRequiresAVisibleAlignedUpperObjectInTheSameView()
    {
        GameObject top = acacia(home);
        byte[][][] flags = view.getTileSettings();
        flags[1][25][25] = 0;
        tick();
        flags[1][25][25] = Constants.TILE_FLAG_VIS_BELOW;
        when(top.getZ()).thenReturn(-513);
        tick();
        when(top.getZ()).thenReturn(-514);
        when(top.getOrientation()).thenReturn(0);
        tick();
        when(top.getOrientation()).thenReturn(512);
        when(top.getLocalLocation()).thenReturn(home.dx(128));
        tick();
        when(top.getLocalLocation()).thenReturn(home);
        when(top.getWorldView()).thenReturn(mock(WorldView.class));
        tick();
        when(top.getWorldView()).thenReturn(view);
        when(top.getSceneMinLocation()).thenReturn(null);
        tick();
        assertTrue(created.isEmpty());
        assertNativeAcacia(top, true);
        when(top.getSceneMinLocation()).thenReturn(new Point(22, 22));
        tick();
        assertNativeAcacia(top, false);
    }

    @Test
    public void acaciaKeepsBothOriginalsUntilMergeAndRegistrationSucceed()
    {
        GameObject top = acacia(home);
        when(copy.getFaceCount()).thenReturn(455, 456);
        tick();
        assertTrue(created.isEmpty());
        assertNativeAcacia(top, true);
        RuneLiteObject visual = mock(RuneLiteObject.class);
        when(visual.isActive()).thenReturn(false, true);
        doReturn(visual).when(client).createRuneLiteObject();
        tick();
        assertNativeAcacia(top, true);
        tick();
        assertNativeAcacia(top, false);
    }

    @Test
    public void acaciaUsesReplacementRenderersOnly()
    {
        GameObject top = acacia(home);
        tick();
        switchToHD();
        when(plugin.config.getConfiguration("hd", "seasonalTheme")).thenReturn("SUMMER");
        tick();
        assertNativeAcacia(top, false);
        when(plugin.config.getConfiguration("hd", "legacyRenderer2")).thenReturn("true");
        tick();
        verify(created.get(0)).setActive(false);
        assertNativeAcacia(top, true);
        when(client.getDrawCallbacks()).thenReturn(null);
        tick();
        assertNativeAcacia(top, true);
        assertEquals(1, created.size());
    }

    @Test
    public void extendedAcaciaFollowsDrawDistanceAsOneTree()
    {
        GameObject top = acacia(home.dy(-35 * 128));
        when(scene.getDrawDistance()).thenReturn(50, 20, 50);
        tick();
        assertNativeAcacia(top, false);
        tick();
        verify(created.get(0)).setActive(false);
        assertNativeAcacia(top, true);
        tick();
        assertNativeAcacia(top, false);
        plugin.shutDown();
        assertNativeAcacia(top, true);
        verify(created.get(1)).setActive(false);
    }

    @Test
    public void theOutlineKnowsEveryTallerTreeAndWhichOriginalsAreStillDrawn()
    {
        assertFalse(plugin.replacesTrees());
        enableGpu();
        tick();
        assertTrue(plugin.replacesTrees());
        List<GameObject> seen = new ArrayList<>();
        plugin.forEachTree((object, visual) ->
        {
            seen.add(object);
            assertSame(created.get(0), visual);
        });
        assertEquals(List.of(tree), seen);
        assertFalse(plugin.keepsOriginal(tree));
        assertFalse(plugin.keepsOriginal(object(ObjectID.TREE)));
        for (Crown crown : List.of(Crown.PINE, Crown.SPIRIT, Crown.TREE_MANGROVE01_DEFAULT01, Crown.DARKWOOD_TREE_DARK02))
        {
            assertFalse(crown.name(), crown.completeTree());
        }
        GameObject spirit = object(ObjectID.SPIRITTREE_SMALL_2OPS), form = object(ObjectID.SPIRITTREE_SMALL);
        spawn(spirit);
        spawn(form);
        assertTrue(plugin.keepsOriginal(spirit));
        assertTrue(plugin.keepsOriginal(form));

        when(client.getDrawCallbacks()).thenReturn(null);
        tick();
        assertFalse("software rendering", plugin.replacesTrees());

        plugin.shutDown();
        verify(plugin.overlays).remove(plugin.outline);
        assertFalse(plugin.replacesTrees());
    }
}
