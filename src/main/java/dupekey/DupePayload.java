package dupekey;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record DupePayload() implements CustomPayload {
    public static final DupePayload INSTANCE = new DupePayload();
    public static final CustomPayload.Id<DupePayload> ID =
            new CustomPayload.Id<>(Identifier.of("dupekey", "dupe"));
    public static final PacketCodec<RegistryByteBuf, DupePayload> CODEC = PacketCodec.unit(INSTANCE);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
