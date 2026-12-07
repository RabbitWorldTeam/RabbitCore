package com.tr4nce.rabbitcore.world;

import com.tr4nce.rabbitcore.Rabbitcore;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class RuleAdvancements {
    public static final ResourceLocation FIREWORK_FALL = id("firework_fall");
    public static final ResourceLocation BLOCKED_GLIDE_FALL = id("blocked_glide_fall");
    public static final ResourceLocation BLOCKED_TELEPORT_COMMAND = id("blocked_teleport_command");

    private RuleAdvancements() {}

    public static void award(ServerPlayer player, ResourceLocation id) {
        var advancement = player.serverLevel().getServer().getAdvancements().get(id);
        if (advancement != null) {
            player.getAdvancements().award(advancement, "triggered");
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Rabbitcore.MODID, path);
    }
}
