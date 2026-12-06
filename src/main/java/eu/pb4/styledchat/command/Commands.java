package eu.pb4.styledchat.command;


import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import eu.pb4.placeholders.api.Placeholders;
import eu.pb4.placeholders.api.ServerPlaceholderContext;
import eu.pb4.placeholders.api.node.TextNode;
import eu.pb4.styledchat.StyledChatMod;
import eu.pb4.styledchat.StyledChatUtils;
import eu.pb4.styledchat.config.ConfigManager;
import eu.pb4.styledchat.config.data.ChatStyleData;
import eu.pb4.styledchat.other.FabricPermissionBridge;
import eu.pb4.styledchat.other.GenericModInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;

import java.util.function.BiConsumer;
import java.util.function.Function;

import static eu.pb4.styledchat.StyledChatUtils.id;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class Commands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registryAccess, net.minecraft.commands.Commands.CommandSelection environment) {
        dispatcher.register(
                literal("styledchat")
                        .requires(FabricPermissionBridge.require(id("main"), true))
                        .executes(Commands::about)

                        .then(literal("reload")
                                .requires(FabricPermissionBridge.require(id("reload"), PermissionLevel.ADMINS))
                                .executes(Commands::reloadConfig)
                        )

                        .then(literal("set")
                                .requires(FabricPermissionBridge.require(id("set"), PermissionLevel.MODERATORS))
                                .then(fillWithProperties(argument("players", EntityArgument.players()),
                                        (x, p) -> x.then(argument("value", StringArgument.greedyString())
                                                .executes((ctx) -> Commands.setProperty(ctx, p.apply(ctx)))
                                        ))
                                )
                        )

                        .then(literal("get")
                                .requires(FabricPermissionBridge.require(id("get"), PermissionLevel.MODERATORS))
                                .then(fillWithProperties(argument("player", EntityArgument.player()),
                                        (x, p) -> x.executes((ctx) -> Commands.getProperty(ctx, p.apply(ctx)))
                                ))
                        )

                        .then(literal("clear")
                                .requires(FabricPermissionBridge.require(id("clear"), PermissionLevel.ADMINS))
                                .then(fillWithProperties(argument("players", EntityArgument.players()),
                                        (x, p) -> x.executes((ctx) -> Commands.clearProperty(ctx, p.apply(ctx)))
                                ).then(literal("*").executes((ctx) -> Commands.clearProperty(ctx, null))))
                        )
        );

        dispatcher.register(
                literal("tellform")
                        .requires(FabricPermissionBridge.require(id("tellform"), PermissionLevel.GAMEMASTERS))

                        .then(argument("targets", EntityArgument.players())
                                .then(argument("message", StringArgument.greedyString())
                                        .executes((context) -> {
                                                    int i = 0;
                                                    Component parsed;


                                                    parsed = Placeholders.SERVER_PLACEHOLDER_PARSER.parseComponent(
                                                            TextNode.asSingle(
                                                                    StyledChatUtils.createParser(context.getSource()).parseNodes(TextNode.of(StringArgument.getString(context, "message")))
                                                            ),
                                                            ServerPlaceholderContext.of(context.getSource()).asParserContext()
                                                    );

                                                    for (var player : EntityArgument.getPlayers(context, "targets")) {
                                                        player.sendSystemMessage(parsed);
                                                    }

                                                    return i;
                                                }
                                        )
                                )
                        )
        );

    }

    private static int getProperty(CommandContext<CommandSourceStack> context, ChatStyleData.PropertyGetSet propertyGetSet) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");

        var data = StyledChatUtils.getPersonalData(player);

        if (data == null) {
            context.getSource().sendSuccess(() -> Component.literal("<not set>").withStyle(ChatFormatting.ITALIC), false);
            return 0;
        } else {
            var val = propertyGetSet.get(data);

            if (val == null) {
                context.getSource().sendSuccess(() -> Component.literal("<not set>").withStyle(ChatFormatting.ITALIC), false);
                return 0;
            }

            context.getSource().sendSuccess(() -> Component.literal(val), false);
            return 1;
        }
    }

    private static int setProperty(CommandContext<CommandSourceStack> context, ChatStyleData.PropertyGetSet propertySet) throws CommandSyntaxException {
        var players = EntityArgument.getPlayers(context, "players");
        var val = StringArgument.getString(context, "value");
        for (var player : players) {
            propertySet.set(StyledChatUtils.getOrCreatePersonalData(player), val);
            StyledChatUtils.updateStyle(player);
        }
        context.getSource().sendSuccess(() -> Component.literal("Changed style of " + players.size() + " player(s)"), false);
        return players.size();
    }

    private static int clearProperty(CommandContext<CommandSourceStack> context, ChatStyleData.PropertyGetSet propertySet) throws CommandSyntaxException {
        var players = EntityArgument.getPlayers(context, "players");
        for (var player : players) {
            if (propertySet != null) {
                propertySet.set(StyledChatUtils.getOrCreatePersonalData(player), null);
            } else {
                StyledChatUtils.clearPersonalStyleData(player);
            }
            StyledChatUtils.updateStyle(player);
        }
        context.getSource().sendSuccess(() -> Component.literal("Cleared style for " + players.size() + " player(s)"), false);
        return players.size();
    }

    private static ArgumentBuilder<CommandSourceStack, ?> fillWithProperties(ArgumentBuilder<CommandSourceStack, ?> base, BiConsumer<ArgumentBuilder<CommandSourceStack, ?>, Function<CommandContext<CommandSourceStack>, ChatStyleData.PropertyGetSet>> command) {
        for (var prop : ChatStyleData.PROPERTIES.entrySet()) {
            var x = literal(prop.getKey());
            command.accept(x, (ctx) -> prop.getValue());
            base = base.then(x);
        }

        {
            var x = argument("id", IdentifierArgument.id())
                    .suggests(SuggestionProviders.serverOnly((server, _, builder) -> {
                        for (var id : server.registryAccess().lookupOrThrow(Registries.CHAT_TYPE).keySet()) {
                            if (!id.getNamespace().equals("minecraft") && !id.equals(StyledChatMod.MESSAGE_TYPE_ID.identifier())) {
                                builder.suggest(id.toString());
                            }
                        }

                        return builder.buildFuture();
                    }));

            command.accept(x, (ctx) -> ChatStyleData.PropertyGetSet.ofCustom(IdentifierArgument.getId(ctx, "id").toString()));
            base = base.then(literal("custom").then(x));
        }

        return base;
    }

    private static int reloadConfig(CommandContext<CommandSourceStack> context) {
        var old = ConfigManager.getConfig().allPossibleAutoCompletionKeys;
        if (ConfigManager.loadConfig(context.getSource().holderLookups())) {
            context.getSource().sendSuccess(() -> Component.literal("Reloaded config!"), false);

            for (var player : context.getSource().getServer().getPlayerList().getPlayers()) {
                StyledChatUtils.sendAutoCompletion(player, old);
            }
        } else {
            context.getSource().sendFailure(Component.literal("Error occurred while reloading config! Check console for more information!").withStyle(ChatFormatting.RED));
        }
        return 1;
    }

    private static int about(CommandContext<CommandSourceStack> context) {
        for (var text : context.getSource().getEntity() instanceof ServerPlayer ? GenericModInfo.getAboutFull() : GenericModInfo.getAboutConsole()) {
            context.getSource().sendSuccess(() -> text, false);
        }


        return 1;
    }
}
