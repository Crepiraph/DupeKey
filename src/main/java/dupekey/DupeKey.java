package dupekey;

import dupekey.mixin.HandledScreenAccessor;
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
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Formatting;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class DupeKey implements ClientModInitializer {
    private ItemStack fake = ItemStack.EMPTY;
    private int index; // inventory slot the fake sits in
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
                    index = client.player.getInventory().getEmptySlot();
                    if (index < 0) { fake = ItemStack.EMPTY; continue; }
                    carried = false;
                    client.player.sendMessage(Text.literal("Fake copy made, open your inventory"), true);
                }
            }
        });

        // The fake item is only drawn on screen; clicks on it never reach the server
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof HandledScreen<?>)) return;

            ScreenEvents.afterRender(screen).register((current, context, mouseX, mouseY, delta) -> {
                if (fake.isEmpty() || client.player == null) return;
                if (carried) {
                    context.drawItem(fake, mouseX - 8, mouseY - 8);
                    return;
                }
                HandledScreenAccessor gui = (HandledScreenAccessor) current;
                for (Slot slot : ((HandledScreen<?>) current).getScreenHandler().slots) {
                    if (slot.inventory != client.player.getInventory()
                            || slot.getIndex() != index || slot.hasStack()) continue;
                    int sx = gui.getX() + slot.x, sy = gui.getY() + slot.y;
                    context.drawItem(fake, sx, sy);
                    if (isOver(mouseX, mouseY, sx, sy)) {
                        context.drawItemTooltip(client.textRenderer, fake, mouseX, mouseY);
                    }
                }
            });

            ScreenMouseEvents.allowMouseClick(screen).register((current, click) -> {
                if (fake.isEmpty() || client.player == null) return true;
                HandledScreenAccessor gui = (HandledScreenAccessor) current;
                for (Slot slot : ((HandledScreen<?>) current).getScreenHandler().slots) {
                    if (slot.inventory != client.player.getInventory() || slot.hasStack()
                            || !isOver(click.x(), click.y(), gui.getX() + slot.x, gui.getY() + slot.y)) continue;
                    if (carried) {
                        index = slot.getIndex();
                        carried = false;
                        return false;
                    }
                    if (slot.getIndex() == index) {
                        carried = true;
                        return false;
                    }
                }
                return !carried; // while carrying the fake, ignore other clicks
            });
        });
    }

    private static boolean isOver(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
    }
}
