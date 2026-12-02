package com.omnimine.net;

import com.omnimine.server.InventoryBreak;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : l'inventaire vient de se briser a l'ecran, le joueur meurt (fin de la video). */
public class InventoryBrokenPacket {

    public InventoryBrokenPacket() {}

    public void encode(FriendlyByteBuf buf) {}

    public static InventoryBrokenPacket decode(FriendlyByteBuf buf) {
        return new InventoryBrokenPacket();
    }

    public static void handle(InventoryBrokenPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null) {
                InventoryBreak.kill(player);
            }
        });
        c.setPacketHandled(true);
    }
}
