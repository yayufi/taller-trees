package com.yayufi.retree;

import java.util.List;
import net.runelite.api.GameObject;
import net.runelite.api.ModelData;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ObjectID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class AutumnTest
{
    private final ConfigManager config = mock(ConfigManager.class);

    @Test
    public void requiresActive117HD()
    {
        PluginManager plugins = mock(PluginManager.class);
        Plugin gpu = mock(Plugin.class);
        Plugin hd = mock(Plugin.class);
        when(gpu.getName()).thenReturn("GPU");
        when(hd.getName()).thenReturn("117 HD");
        when(plugins.getPlugins()).thenReturn(List.of(gpu, hd));
        when(plugins.isPluginActive(gpu)).thenReturn(true);
        assertFalse(Autumn.hdActive(null));
        assertFalse(Autumn.hdActive(plugins));
        when(plugins.isPluginActive(hd)).thenReturn(true);
        assertTrue(Autumn.hdActive(plugins));
    }

    @Test
    public void automaticDefaultsToNorthernAutumnAndHonorsSouthernHemisphere()
    {
        for (int month = 1; month <= 12; month++)
        {
            assertEquals(month >= 9 && month <= 11, Autumn.enabled(config, month));
        }
        when(config.getConfiguration("hd", "seasonalTheme")).thenReturn("AUTOMATIC");
        when(config.getConfiguration("hd", "seasonalHemisphere")).thenReturn("SOUTHERN");
        for (int month = 1; month <= 12; month++)
        {
            assertEquals(month >= 3 && month <= 5, Autumn.enabled(config, month));
        }
    }

    @Test
    public void explicitSeasonAndFoliageSwitchTakePrecedence()
    {
        assertFalse(Autumn.enabled(null));
        when(config.getConfiguration("hd", "seasonalTheme")).thenReturn("SUMMER", "WINTER", "AUTUMN");
        assertFalse(Autumn.enabled(config, 10));
        assertFalse(Autumn.enabled(config, 10));
        assertTrue(Autumn.enabled(config));
        when(config.getConfiguration("hd", "seasonalFoliage")).thenReturn("false");
        assertFalse(Autumn.enabled(config, 10));
    }

    private Autumn palette(int id, int x, int y)
    {
        GameObject tree = mock(GameObject.class);
        when(tree.getId()).thenReturn(id);
        when(tree.getWorldLocation()).thenReturn(new WorldPoint(x, y, 0));
        return Autumn.forTree(tree);
    }

    @Test
    public void treesSharingTheSameModelCanHaveDifferentSeasonalColors()
    {
        assertEquals(Autumn.YELLOW, palette(ObjectID.TREE2, 3178, 3216));
        assertEquals(Autumn.ORANGE, palette(ObjectID.NEWBIETREE2, 3178, 3216));
        assertEquals(Autumn.RED, palette(ObjectID.OAKTREE, 3192, 3213));
        assertEquals(Autumn.YELLOW, palette(ObjectID.POH_SPIRIT_TREE, 3200, 3200));
        assertEquals(Autumn.NONE, palette(ObjectID.POH_SPIRIT_RING, 3200, 3200));
        assertEquals(Autumn.NONE, palette(ObjectID.TREE_AUTUMN01, 3200, 3200));
        assertEquals(Autumn.NONE, palette(ObjectID.WILLOWTREE, 3200, 3200));
        assertEquals(Autumn.NONE, palette(ObjectID.YEWTREE, 3200, 3200));
    }

    @Test
    public void warmExceptionsFollowTheTreeAcrossTheKaramjaShoreline()
    {
        assertEquals(Autumn.NONE, palette(ObjectID.TREE, 2945, 3151));
        assertEquals(Autumn.ORANGE, palette(ObjectID.TREE, 2965, 3197));
        assertEquals(Autumn.NONE, palette(ObjectID.TREE2, 1320, 2934));
        assertEquals(Autumn.NONE, palette(ObjectID.TREE, 1408, 2867)); // Aldarin tree spans two regions.
        assertEquals(Autumn.NONE, palette(ObjectID.OAKTREE, 1329, 2952));
        assertEquals(Autumn.RED, palette(ObjectID.NEWBIEOAKTREE, 1329, 2952));
    }

    @Test
    public void onlyRemapsOriginalLeafSidesAndTops()
    {
        ModelData data = mock(ModelData.class);
        Autumn.NONE.apply(data);
        verifyNoInteractions(data);
        Autumn.YELLOW.apply(data);
        Autumn.ORANGE.apply(data);
        Autumn.RED.apply(data);
        verify(data).retexture((short) 8, (short) 30);
        verify(data).retexture((short) 60, (short) 30);
        verify(data).retexture((short) 8, (short) 213);
        verify(data).retexture((short) 60, (short) 214);
        verify(data).retexture((short) 8, (short) 33);
        verify(data).retexture((short) 60, (short) 33);
        verifyNoMoreInteractions(data);
    }

    @Test
    public void noAutumnPaletteUsesTheRedCrossPlaceholder()
    {
        ModelData data = mock(ModelData.class);
        for (Autumn palette : Autumn.values())
        {
            palette.apply(data);
        }
        verify(data, never()).retexture(anyShort(), eq((short) 58));
    }
}
