package net.foxmediax.oneblockplus.network;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record WelcomeProgressPayload(
        int step
) implements CustomPacketPayload {

    public static final Type<WelcomeProgressPayload> TYPE =
            new Type<>(
                    Identifier.fromNamespaceAndPath(
                            OneBlockPlus.MOD_ID,
                            "welcome_progress"
                    )
            );

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            WelcomeProgressPayload
            > STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            WelcomeProgressPayload::step,
            WelcomeProgressPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}