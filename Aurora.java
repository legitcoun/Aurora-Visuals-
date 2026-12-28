package dev.aurora;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.aurora.fx.Effects;
import dev.aurora.fx.Extras;
import dev.aurora.gui.Menu3DScreen;
import dev.aurora.gui.MenuScreen;
import dev.aurora.hud.Hud;
import dev.aurora.hud.Tps;
import dev.aurora.lyrics.Lyrics;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Aurora implements ClientModInitializer {
    public static final String ID = "auroravisuals";
    public static final Logger LOG = LoggerFactory.getLogger(ID);

    @Override
    public void onInitializeClient() {
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.auroravisuals.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "key.category.auroravisuals.main"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) mc.setScreen(Menu3DScreen.open());
            Effects.tick(mc);
            Extras.tick(mc);
            Lyrics.tick();
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide()) {
                Effects.attack(entity);
                Extras.attack();
            }
            return InteractionResult.PASS;
        });

        WorldRenderEvents.AFTER_ENTITIES.register(Effects::render);
        WorldRenderEvents.AFTER_ENTITIES.register(Extras::world);
        WorldRenderEvents.AFTER_ENTITIES.register(Extras::outline);
        WorldRenderEvents.AFTER_ENTITIES.register(Menu3DScreen::world);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> Tps.reset());

        HudRenderCallback.EVENT.register((graphics, delta) -> {
            Extras.screen(graphics);
            Hud.render(graphics);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("aurora")
                        .then(ClientCommandManager.literal("song")
                                .then(ClientCommandManager.argument("query", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            Lyrics.manual(StringArgumentType.getString(ctx, "query"));
                                            ctx.getSource().sendFeedback(Component.literal("Aurora: searching lyrics..."));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("auto").executes(ctx -> {
                            Lyrics.auto();
                            ctx.getSource().sendFeedback(Component.literal("Aurora: automatic song detection"));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("offset")
                                .then(ClientCommandManager.argument("ms", IntegerArgumentType.integer(-10000, 10000))
                                        .executes(ctx -> {
                                            Config.get().lyricsOffsetMs = IntegerArgumentType.getInteger(ctx, "ms");
                                            Config.save();
                                            return 1;
                                        })))));
    }
}
