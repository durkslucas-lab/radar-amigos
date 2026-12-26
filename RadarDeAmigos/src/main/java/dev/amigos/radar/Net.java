package dev.amigos.radar;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class Net {
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("radaramigos", path);
    }

    public record Amigo(UUID uuid, String nick, String dimensao, double x, double y, double z) {
        static final StreamCodec<RegistryFriendlyByteBuf, Amigo> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Amigo::uuid,
                ByteBufCodecs.STRING_UTF8, Amigo::nick,
                ByteBufCodecs.STRING_UTF8, Amigo::dimensao,
                ByteBufCodecs.DOUBLE, Amigo::x,
                ByteBufCodecs.DOUBLE, Amigo::y,
                ByteBufCodecs.DOUBLE, Amigo::z,
                Amigo::new);
    }

    /** Servidor -> cliente: só quem aceitou compartilhar. */
    public record Lista(List<Amigo> amigos) implements CustomPacketPayload {
        public static final Type<Lista> TYPE = new Type<>(id("lista"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Lista> CODEC = StreamCodec.composite(
                Amigo.CODEC.apply(ByteBufCodecs.list()), Lista::amigos, Lista::new);

        @Override
        public Type<Lista> type() { return TYPE; }
    }

    /** Cliente -> servidor: ligar ou desligar o compartilhamento. */
    public record Compartilhar(boolean ligado) implements CustomPacketPayload {
        public static final Type<Compartilhar> TYPE = new Type<>(id("compartilhar"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Compartilhar> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Compartilhar::ligado, Compartilhar::new);

        @Override
        public Type<Compartilhar> type() { return TYPE; }
    }
}
