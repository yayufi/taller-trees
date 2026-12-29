package com.yayufi.retree;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collection;
import net.runelite.api.GameObject;
import net.runelite.api.ModelData;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ObjectID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;

// 117 HD selects autumn leaves by scenery ID. A RuneLiteObject has no
// scenery ID, so approximate those materials with textures from the game.
enum Autumn
{
    NONE(-1, -1),
    YELLOW(30, 30), // HD turns willow leaves gold in autumn.
    ORANGE(213, 214), // Native autumn tree sides and tiled top.
    RED(33, 33); // Maple leaves.

    private final short side;
    private final short top;

    Autumn(int side, int top)
    {
        this.side = (short) side;
        this.top = (short) top;
    }

    static boolean hdActive(PluginManager plugins)
    {
        Collection<Plugin> installed = plugins == null ? null : plugins.getPlugins();
        if (installed != null)
        {
            for (Plugin plugin : installed)
            {
                if (plugin != null && "117 HD".equals(plugin.getName()) && plugins.isPluginActive(plugin))
                {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean enabled(ConfigManager config)
    {
        return enabled(config, LocalDate.now(ZoneOffset.UTC).getMonthValue());
    }

    static boolean enabled(ConfigManager config, int month)
    {
        if (config == null || "false".equalsIgnoreCase(config.getConfiguration("hd", "seasonalFoliage")))
        {
            return false;
        }
        String theme = config.getConfiguration("hd", "seasonalTheme");
        if (theme != null && !"AUTOMATIC".equals(theme))
        {
            return "AUTUMN".equals(theme);
        }
        boolean southern = "SOUTHERN".equals(config.getConfiguration("hd", "seasonalHemisphere"));
        return southern ? month >= 3 && month <= 5 : month >= 9 && month <= 11;
    }

    static Autumn forTree(GameObject tree)
    {
        if (tree == null)
        {
            return NONE;
        }
        switch (tree.getId())
        {
            // These overrides apply even in warm regions.
            case ObjectID.LIGHTTREE2:
            case ObjectID.POH_SPIRIT_TREE:
                return YELLOW;
            case ObjectID.NEWBIETREE:
            case ObjectID.NEWBIETREE2:
                return ORANGE;
            case ObjectID.NEWBIEOAKTREE:
                return RED;
            case ObjectID.TREE2:
            case ObjectID.TREE3:
            case ObjectID.ZEP_TREE3:
            case ObjectID.TUT2_TREE2:
            case ObjectID.TUT2_TREE2_NOOP:
            case ObjectID.GIM_TREE:
                return warm(tree.getWorldLocation()) ? NONE : YELLOW;
            case ObjectID.TREE:
            case ObjectID.LIGHTTREE:
            case ObjectID.ZEP_TREE:
            case ObjectID.TUT2_TREE:
            case ObjectID.TUT2_TREE_NOOP:
                return warm(tree.getWorldLocation()) ? NONE : ORANGE;
            case ObjectID.OAKTREE:
            case ObjectID.OAKTREE_NOOP:
            case ObjectID.TREE_OAK_DEFAULT01:
            case ObjectID.TUT2_OAK:
            case ObjectID.TUT2_OAK_NOOP:
            case ObjectID.GIM_OAKTREE:
                return warm(tree.getWorldLocation()) ? NONE : RED;
            default:
                return NONE;
        }
    }

    // Only regions with these trees in 117 HD's WARM_REGIONS. Region 11825
    // spans both Karamja and the mainland, so check the shoreline there.
    private static boolean warm(WorldPoint point)
    {
        if (point == null)
        {
            return false;
        }
        switch (point.getRegionID())
        {
            case 5165: case 5166: case 5420: case 5421: case 5422: case 5676: case 5678:
            case 7723: case 8234: case 9770: case 10018: case 10274:
            case 11569: case 12583: case 13363:
                return true;
            case 11825:
                int x = point.getX();
                int y = point.getY();
                return (x <= 2957 && y >= 3141 && y <= 3162)
                    || (x >= 2958 && x <= 2963 && y >= 3145 && y <= 3150);
            default:
                return false;
        }
    }

    void apply(ModelData data)
    {
        if (this != NONE)
        {
            data.retexture((short) 8, side);
            data.retexture((short) 60, top);
        }
    }
}
