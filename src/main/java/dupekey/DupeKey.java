package dupekey;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.UUID;

public class DupeKey implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("dupekey", "main"));
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.dupekey.dupe", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) dupe(client);
        });
    }

    private void dupe(MinecraftClient client) {
        if (client.player == null) return;
        MinecraftServer server = client.getServer(); // null on multiplayer servers
        if (server == null) {
            // Visual only: this changes your screen, not the server's inventory
            ItemStack held = client.player.getMainHandStack();
            int slot = client.player.getInventory().getEmptySlot();
            if (held.isEmpty() || slot < 0) return;
            client.player.getInventory().setStack(slot, tagged(held));
            client.player.sendMessage(Text.literal("Duplicated!"), true);
            return;
        }
        UUID id = client.player.getUuid();
        server.execute(() -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
            if (player == null) return;
            ItemStack held = player.getMainHandStack();
            if (held.isEmpty()) return;
            player.getInventory().offerOrDrop(tagged(held));
            player.currentScreenHandler.sendContentUpdates();
        });
    }

    // Same item and name, plus a glint and a purple "Duped" line
    private static ItemStack tagged(ItemStack original) {
        ItemStack copy = original.copy();
        copy.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("Duped").formatted(Formatting.DARK_PURPLE))));
        copy.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        return copy;
    }
}
