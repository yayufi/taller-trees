package com.yayufi.retree;

import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

final class CrownModels
{
    private CrownModels()
    {
    }

    static Model build(Crown crown, Client client)
    {
        return build(crown, client, 0, TreeVisuals.Mode.LAYERED);
    }

    static Model build(Crown crown, Client client, int turn, TreeVisuals.Mode mode)
    {
        ModelData mesh = crown.assemble(client, Autumn.NONE, mode);
        return mesh == null ? null : crown.light(mesh, turn);
    }
}
