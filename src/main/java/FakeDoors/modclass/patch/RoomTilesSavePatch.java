package FakeDoors.modclass.patch;

import FakeDoors.modclass.room.AssignedRoomTilesManager;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.save.SaveData;
import necesse.level.maps.levelData.settlementData.SettlementRoomsManager;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = SettlementRoomsManager.class, name = "addSaveData", arguments = {SaveData.class})
public class RoomTilesSavePatch {

    @Advice.OnMethodExit
    public static void onExit(@Advice.This SettlementRoomsManager manager, @Advice.Argument(0) SaveData save) {
        AssignedRoomTilesManager.get(manager.data).addSaveData(save);
    }
}