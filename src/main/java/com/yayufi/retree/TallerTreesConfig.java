package com.yayufi.retree;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("tallertrees")
public interface TallerTreesConfig extends Config
{
    @ConfigItem(
        keyName = "outlineBehindTrees",
        name = "Outline behind trees",
        description = "Shows the parts of your character that a taller tree covers as a white outline."
    )
    default boolean outlineBehindTrees()
    {
        return false;
    }
}
