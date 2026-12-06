package eu.pb4.styledchat.mixin;

import com.mojang.brigadier.CommandDispatcher;
import eu.pb4.styledchat.command.Commands;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.commands.Commands.class)
public class CommandsMixin {

    @Inject(method = "registerVanillaCommands", at = @At("TAIL"))
    private static void styledChat_registerCommand(CommandDispatcher<CommandSourceStack> dispatcher, net.minecraft.commands.Commands.CommandSelection commandSelection, CommandBuildContext context, CallbackInfo ci) {
        Commands.register(dispatcher, context, commandSelection);
    }
}
