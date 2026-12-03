package FakeDoors.modclass.patch;

import java.lang.reflect.Field;
import FakeDoors.modclass.room.RoomStatsMerger;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.level.maps.levelData.settlementData.SettlementRoom;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = SettlementRoom.class, name = "calculateStats", arguments = {})
public class SettlementRoomStatsPatch {

    @Advice.OnMethodEnter
    public static boolean onEnter(@Advice.This SettlementRoom room) {
        try {
            Field calculatedStatsField = SettlementRoom.class.getDeclaredField("calculatedStats");
            calculatedStatsField.setAccessible(true);
            return calculatedStatsField.getBoolean(room);
        } catch (ReflectiveOperationException e) {
            e.printStackTrace();
            return true;
        }
    }

    @Advice.OnMethodExit
    public static void onExit(@Advice.This SettlementRoom room, @Advice.Enter boolean wasAlreadyCalculated) {
        if (wasAlreadyCalculated) {
            return;
        }
        RoomStatsMerger.merge(room);
    }
}