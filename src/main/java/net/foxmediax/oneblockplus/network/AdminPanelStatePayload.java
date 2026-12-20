
package net.foxmediax.oneblockplus.network;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record AdminPanelStatePayload(
        boolean authorized,
        int mode,
        String players,
        String message,
        boolean blockCounterVisible,
        boolean commandFeedbackEnabled
) implements CustomPacketPayload {

    public static final Type<AdminPanelStatePayload> TYPE =
            new Type<>(
                    Identifier.fromNamespaceAndPath(
                            OneBlockPlus.MOD_ID,
                            "admin_panel_state"
                    )
            );

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            AdminPanelStatePayload
            > STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            AdminPanelStatePayload::authorized,

            ByteBufCodecs.VAR_INT,
            AdminPanelStatePayload::mode,

            ByteBufCodecs.STRING_UTF8,
            AdminPanelStatePayload::players,

            ByteBufCodecs.STRING_UTF8,
            AdminPanelStatePayload::message,

            ByteBufCodecs.BOOL,
            AdminPanelStatePayload::blockCounterVisible,

            ByteBufCodecs.BOOL,
            AdminPanelStatePayload::commandFeedbackEnabled,

            AdminPanelStatePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
