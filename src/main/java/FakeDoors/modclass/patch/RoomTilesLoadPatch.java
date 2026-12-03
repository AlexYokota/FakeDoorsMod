package FakeDoors.modclass.patch;

import FakeDoors.modclass.room.AssignedRoomTilesManager;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.save.LoadData;
import necesse.level.maps.levelData.settlementData.SettlementRoomsManager;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = SettlementRoomsManager.class, name = "loadSaveData", arguments = {LoadData.class, int.class, int.class})
public class RoomTilesLoadPatch {

    @Advice.OnMethodExit
    public static void onExit(@Advice.This SettlementRoomsManager manager, @Advice.Argument(0) LoadData save, @Advice.Argument(1) int tileXOffset, @Advice.Argument(2) int tileYOffset) {
        AssignedRoomTilesManager.get(manager.data).loadSaveData(save, tileXOffset, tileYOffset);
    }
}