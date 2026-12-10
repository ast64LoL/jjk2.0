package com.jjk;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import org.lwjgl.glfw.GLFW;

public class JjkClient implements ClientModInitializer {
    /** Z X C V — рядом с WASD, четыре слота способностей. Меняются в настройках управления. */
    static final KeyBinding[] KEYS = new KeyBinding[4];

    @Override
    public void onInitializeClient() {
        int[] codes = {GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V};
        for (int i = 0; i < 4; i++) {
            KEYS[i] = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.jjk.ability" + (i + 1), InputUtil.Type.KEYSYM, codes[i], "category.jjk"));
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.currentScreen != null) return;
            for (int i = 0; i < 4; i++) {
                while (KEYS[i].wasPressed()) send(i);
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Jjk.SYNC, (client, handler, buf, sender) -> {
            int ord = buf.readVarInt();
            float energy = buf.readFloat();
            int n = buf.readVarInt();
            int[] cd = new int[n];
            for (int i = 0; i < n; i++) cd[i] = buf.readVarInt();
            client.execute(() -> {
                Technique[] all = Technique.values();
                if (ord < 0 || ord >= all.length) return;
                ClientState.technique = all[ord];
                ClientState.energy = energy;
                ClientState.cooldowns = cd;
            });
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.technique = null);
        HudRenderCallback.EVENT.register(JjkHud::render);
    }

    static void send(int slot) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(slot);
        ClientPlayNetworking.send(Jjk.ACTION, buf);
    }
}
