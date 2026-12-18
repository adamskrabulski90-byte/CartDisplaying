package pl.nocart;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;

public class NoCartMod implements ClientModInitializer {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_FILE =
            FabricLoader.getInstance().getConfigDir().resolve("nocartinteract.json");

    private static boolean enabled = true;
    private static KeyBinding toggleKey;

    private static final class Data {
        boolean enabled = true;
    }

    @Override
    public void onInitializeClient() {
        loadConfig();

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.nocartinteract.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "category.nocartinteract"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                toggle(client);
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("nocart").executes(ctx -> {
                    toggle(MinecraftClient.getInstance());
                    return 1;
                })));

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (enabled && entity instanceof AbstractMinecartEntity) {
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
    }

    private static void toggle(MinecraftClient client) {
        enabled = !enabled;
        saveConfig();
        if (client != null && client.player != null) {
            client.player.sendMessage(Text.literal(
                    "Blokada wagonikow: " + (enabled ? "\u00a7aWLACZONA" : "\u00a7cWYLACZONA")), true);
        }
    }

    private static void loadConfig() {
        try {
            if (Files.exists(CONFIG_FILE)) {
                Data d = GSON.fromJson(Files.readString(CONFIG_FILE), Data.class);
                if (d != null) enabled = d.enabled;
            } else {
                saveConfig();
            }
        } catch (Exception e) {
            enabled = true;
            saveConfig();
        }
    }

    private static void saveConfig() {
        try {
            Data d = new Data();
            d.enabled = enabled;
            Files.writeString(CONFIG_FILE, GSON.toJson(d));
        } catch (Exception ignored) {
        }
    }
}
