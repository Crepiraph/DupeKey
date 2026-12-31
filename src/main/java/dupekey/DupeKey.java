package dupekey;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Formatting;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class DupeKey implements ClientModInitializer {
    private ItemStack fake = ItemStack.EMPTY;
    private int x, y;
    private boolean carried;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("dupekey", "main"));
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.dupekey.dupe", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) {
                if (client.player == null) return;
                if (ClientPlayNetworking.canSend(DupePayload.ID)) {
                    ClientPlayNetworking.send(DupePayload.INSTANCE);
                } else {
                    ItemStack held = client.player.getMainHandStack();
                    if (held.isEmpty()) continue;
                    fake = held.copy();
                    fake.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                            Text.literal("Duped").formatted(Formatting.DARK_PURPLE))));
                    fake.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
                    x = 10;
                    y = 10;
                    carried = false;
                    client.player.sendMessage(Text.literal("Fake copy made, open your inventory"), true);
                }
            }
        });

        // The fake item is only drawn on screen; clicks on it never reach the server
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof HandledScreen<?>)) return;

            ScreenEvents.afterRender(screen).register((current, context, mouseX, mouseY, delta) -> {
                if (fake.isEmpty()) return;
                if (carried) {
                    x = mouseX - 8;
                    y = mouseY - 8;
                }
                context.drawItem(fake, x, y);
                if (!carried && isOver(mouseX, mouseY)) {
                    context.drawItemTooltip(client.textRenderer, fake, mouseX, mouseY);
                }
            });

            ScreenMouseEvents.allowMouseClick(screen).register((current, click) -> {
                if (fake.isEmpty() || !(carried || isOver(click.x(), click.y()))) return true;
                carried = !carried;
                return false;
            });
        });
    }

    private boolean isOver(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
    }
}
