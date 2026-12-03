package FakeDoors.modclass.room;

import java.awt.Point;
import java.util.ArrayList;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.SettlementBed;
import necesse.level.maps.levelData.settlementData.SettlementRoom;

public class RoomTilesSnapshotUtil {

    public static ArrayList<Point> buildSnapshot(ServerSettlementData serverData, int bedTileX, int bedTileY) {
        ArrayList<Point> result = new ArrayList<>();
        SettlementBed bed = serverData.addOrValidateBed(bedTileX, bedTileY, true);
        if (bed == null) {
            return result;
        }
        SettlementRoom room = bed.getRoom();
        if (room == null) {
            return result;
        }
        for (Point tile : room.getRoomTiles()) {
            result.add(tile);
        }
        return result;
    }
}