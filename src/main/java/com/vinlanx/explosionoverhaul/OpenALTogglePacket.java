package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.DeafnessConcussionEffect;
import com.vinlanx.explosionoverhaul.client.LowPassConcussionEffect;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public class OpenALTogglePacket implements CustomPacketPayload {
   public static final Type<OpenALTogglePacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "open_a_l_toggle"));
   public static final StreamCodec<FriendlyByteBuf, OpenALTogglePacket> STREAM_CODEC = StreamCodec.of((buf, msg) -> msg.encode(buf), OpenALTogglePacket::decode);
   private final String target;
   private final boolean enabled;

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public OpenALTogglePacket(String target, boolean enabled) {
      this.target = target;
      this.enabled = enabled;
   }

   public OpenALTogglePacket(FriendlyByteBuf buf) {
      this.target = buf.readUtf(32767);
      this.enabled = buf.readBoolean();
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.target);
      buf.writeBoolean(this.enabled);
   }

   public static OpenALTogglePacket decode(FriendlyByteBuf buf) {
      return new OpenALTogglePacket(buf);
   }

   public static void handle(OpenALTogglePacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
      NetworkEvent.Context ctx = ctxSupplier.get();
      ctx.enqueueWork(() -> ClientDistExecutor.run(() -> {
         String t = packet.target.toLowerCase();
         if (t.equals("deafness")) {
            DeafnessConcussionEffect.enabled = packet.enabled;
            DeafnessConcussionEffect.debugShowChat = packet.enabled;
            if (DeafnessConcussionEffect.debugShowChat && Minecraft.getInstance().player != null) {
               Minecraft.getInstance().player.sendSystemMessage(Component.literal("Deafness effect set to " + (packet.enabled ? "ON" : "OFF")));
            }
         } else if (t.equals("lowpass") || t.equals("low_pass")) {
            LowPassConcussionEffect.enabled = packet.enabled;
            LowPassConcussionEffect.debugShowChat = packet.enabled;
            if (LowPassConcussionEffect.debugShowChat && Minecraft.getInstance().player != null) {
               Minecraft.getInstance().player.sendSystemMessage(Component.literal("LowPass effect set to " + (packet.enabled ? "ON" : "OFF")));
            }
         }
      }));
      ctx.setPacketHandled(true);
   }
}
