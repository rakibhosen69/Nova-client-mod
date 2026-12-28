package dev.nova.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public class NovaClient implements ClientModInitializer {
    public static KeyBinding MENU, ZOOM, FREELOOK, WP_ADD, WP_CLEAR;

    private static KeyBinding key(String n, int k) { return KeyBindingHelper.registerKeyBinding(Compat.newKey("key.novaclient." + n, k)); }

    @Override
    public void onInitializeClient() {
        NovaConfig.load();
        MENU = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        ZOOM = key("zoom", GLFW.GLFW_KEY_C);
        FREELOOK = key("freelook", GLFW.GLFW_KEY_LEFT_ALT);
        WP_ADD = key("wp_add", GLFW.GLFW_KEY_B);
        WP_CLEAR = key("wp_clear", GLFW.GLFW_KEY_N);

        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> SkinManager.loadSaved());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Features.tick(mc);
            if (mc.currentScreen instanceof TitleScreen && mc.getOverlay() == null) mc.setScreen(new NovaTitleScreen());
            while (MENU.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new NovaMenuScreen());
        });
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> Hud.render(ctx));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof LivingEntity) Features.onAttack();
            return ActionResult.PASS;
        });
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> Features.onMessage(msg.getString()));

        // Shulker Preview: list the contents of shulker boxes / bundles in the item tooltip
        ItemTooltipCallback.EVENT.register((stack, ctx, type, lines) -> {
            if (!Mods.on("Shulker Preview")) return;
            ContainerComponent c = stack.get(DataComponentTypes.CONTAINER);
            if (c == null) return;
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (ItemStack s : c.iterateNonEmpty()) counts.merge(s.getName().getString(), s.getCount(), Integer::sum);
            int shown = 0;
            for (var e : counts.entrySet()) {
                if (shown++ >= 14) { lines.add(Text.literal("+" + (counts.size() - 14) + " more").formatted(Formatting.GRAY)); break; }
                lines.add(Text.literal(e.getValue() + "x " + e.getKey()).formatted(Formatting.GRAY));
            }
        });
    }
}
