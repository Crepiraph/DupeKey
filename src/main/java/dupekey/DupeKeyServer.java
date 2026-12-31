package dupekey;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class DupeKeyServer implements ModInitializer {
    private static final String OWNER = "Crepiraph"; // only this player can dupe

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(DupePayload.ID, DupePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DupePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (!player.getName().getString().equals(OWNER)) return;
            ItemStack held = player.getMainHandStack();
            if (held.isEmpty()) return;
            ItemStack copy = held.copy();
            copy.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                    Text.literal("Duped").formatted(Formatting.DARK_PURPLE))));
            copy.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            player.getInventory().offerOrDrop(copy);
            player.currentScreenHandler.sendContentUpdates();
        });
    }
}
