package com.hidenpcs;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class HideNpcsClient implements ClientModInitializer {
    private static boolean hideEnabled = false;
    private static KeyBinding toggleKey;

    private static final boolean HIDE_NPC_HOLOGRAMS = true;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hidenpcs.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                hideEnabled = !hideEnabled;
                if (client.player != null) {
                    Text status = hideEnabled
                            ? Text.literal("Hide NPCs: ON").formatted(Formatting.GREEN)
                            : Text.literal("Hide NPCs: OFF").formatted(Formatting.RED);
                    client.player.sendMessage(status, true);
                }
            }
        });
    }

    public static boolean isHideEnabled() {
        return hideEnabled;
    }

    public static boolean isServerNpc(Entity entity) {
        if (isFakePlayerNpc(entity)) {
            return true;
        }
        if (HIDE_NPC_HOLOGRAMS && isNpcHologram(entity)) {
            return true;
        }
        return false;
    }

    private static boolean isFakePlayerNpc(Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(entity instanceof AbstractClientPlayerEntity player)) {
            return false;
        }
        if (client.player == null || player == client.player) {
            return false;
        }

        if (player.getUuid().version() == 2) {
            return true;
        }

        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (handler != null && handler.getPlayerListEntry(player.getUuid()) == null) {
            return true;
        }

        return false;
    }

    private static boolean isNpcHologram(Entity entity) {
        if (!(entity instanceof ArmorStandEntity) && !(entity instanceof DisplayEntity.TextDisplayEntity)) {
            return false;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return false;
        }

        Box searchBox = entity.getBoundingBox().expand(0.8, 2.5, 0.8);
        List<AbstractClientPlayerEntity> nearbyNpcs = client.world.getEntitiesByClass(
                AbstractClientPlayerEntity.class,
                searchBox,
                HideNpcsClient::isFakePlayerNpc
        );
        return !nearbyNpcs.isEmpty();
    }
}
