package net.foxmediax1.oneblockplus.network;

import net.foxmediax1.oneblockplus.OneBlockPlus;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record AdminPanelActionPayload(
        String action,
        String target
) implements CustomPacketPayload {

    public static final Type<AdminPanelActionPayload> TYPE =
            new Type<>(
                    Identifier.fromNamespaceAndPath(
                            OneBlockPlus.MOD_ID,
                            "admin_panel_action"
                    )
            );

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            AdminPanelActionPayload
            > STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            AdminPanelActionPayload::action,
            ByteBufCodecs.STRING_UTF8,
            AdminPanelActionPayload::target,
            AdminPanelActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}