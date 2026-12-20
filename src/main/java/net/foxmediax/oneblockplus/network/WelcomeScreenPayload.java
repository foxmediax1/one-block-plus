package net.foxmediax.oneblockplus.network;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record WelcomeScreenPayload(
        int step,
        String language
) implements CustomPacketPayload {

    public static final Type<WelcomeScreenPayload> TYPE =
            new Type<>(
                    Identifier.fromNamespaceAndPath(
                            OneBlockPlus.MOD_ID,
                            "welcome_screen"
                    )
            );

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            WelcomeScreenPayload
            > STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            WelcomeScreenPayload::step,
            ByteBufCodecs.STRING_UTF8,
            WelcomeScreenPayload::language,
            WelcomeScreenPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}