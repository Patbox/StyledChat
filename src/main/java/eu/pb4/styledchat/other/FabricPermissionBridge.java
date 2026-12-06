package eu.pb4.styledchat.other;

import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.fabricmc.fabric.api.permission.v1.PermissionNode;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionLevel;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;


public class FabricPermissionBridge {
    public static boolean checkPermission(PermissionContextOwner player, Identifier permission, PermissionLevel level) {
        return player.checkPermission(permission, level);
    }

    public static boolean checkPermission(PermissionContextOwner player, Identifier permission, boolean defaultValue) {
        return player.checkPermission(permission, defaultValue);
    }

    public static Predicate<CommandSourceStack> require(Identifier permission, PermissionLevel level) {
        return PermissionPredicates.require(permission, level);
    }

    public static Predicate<CommandSourceStack> require(Identifier permission, boolean def) {
        return PermissionPredicates.require(permission, def);
    }

    @Nullable
    public static String checkPermissionString(PermissionContextOwner player, Identifier permission) {
        return player.checkPermission(PermissionNode.ofString(permission));
    }
}