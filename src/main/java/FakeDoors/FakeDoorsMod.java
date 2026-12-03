package FakeDoors;

import FakeDoors.modclass.packet.PacketAdjustRoomTiles;
import FakeDoors.modclass.packet.PacketRequestRoomTilesSnapshot;
import FakeDoors.modclass.packet.PacketRoomTilesRejected;
import FakeDoors.modclass.packet.PacketRoomTilesSnapshot;
import FakeDoors.modclass.recipe.FakeDoorRecipeSetup;
import necesse.engine.modLoader.annotations.ModEntry;
import necesse.engine.registries.PacketRegistry;

@ModEntry
public class FakeDoorsMod {

    public void init() {
        PacketRegistry.registerPacket(PacketAdjustRoomTiles.class);
        PacketRegistry.registerPacket(PacketRequestRoomTilesSnapshot.class);
        PacketRegistry.registerPacket(PacketRoomTilesSnapshot.class);
        PacketRegistry.registerPacket(PacketRoomTilesRejected.class);
    }

    public void initResources() {
    }

    public void postInit() {
        FakeDoorRecipeSetup.registerAll();
    }
}