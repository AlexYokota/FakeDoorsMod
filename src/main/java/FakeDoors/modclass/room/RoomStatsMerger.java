package FakeDoors.modclass.room;

import java.awt.Point;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import necesse.engine.registries.ObjectLayerRegistry;
import necesse.engine.util.PointHashSet;
import necesse.level.gameObject.GameObject;
import necesse.level.gameObject.HappinessObject;
import necesse.level.gameObject.furniture.RoomFurniture;
import necesse.level.gameTile.GameTile;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.LevelSettler;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.SettlementBed;
import necesse.level.maps.levelData.settlementData.SettlementRoom;
import necesse.level.maps.regionSystem.ConnectedSubRegionsResult;
import necesse.level.maps.regionSystem.SubRegion;

public class RoomStatsMerger {

    public static class BedPositionComparator implements Comparator<SettlementBed> {
        @Override
        public int compare(SettlementBed a, SettlementBed b) {
            if (a.tileY != b.tileY) {
                return Integer.compare(a.tileY, b.tileY);
            }
            return Integer.compare(a.tileX, b.tileX);
        }
    }

    public static class HappinessBonusComparator implements Comparator<HappinessObject> {
        @Override
        public int compare(HappinessObject a, HappinessObject b) {
            return Integer.compare(b.getHappinessBonus(), a.getHappinessBonus());
        }
    }

    private static void incrementCount(HashMap<String, Integer> map, String key) {
        Integer current = map.get(key);
        if (current == null) {
            map.put(key, 1);
        } else {
            map.put(key, current + 1);
        }
    }

    private static HashSet<Point> getNaturalRegionTiles(ServerSettlementData data, int tileX, int tileY) {
        HashSet<Point> tiles = new HashSet<>();
        Level level = data.getLevel();
        if (level.isOutside(tileX, tileY)) {
            return tiles;
        }
        ConnectedSubRegionsResult connected = level.regionManager.getRoomConnectedByTile(tileX, tileY, true, 2000);
        if (connected == null) {
            return tiles;
        }
        for (SubRegion subRegion : connected.connectedRegions) {
            for (Point tile : subRegion.getLevelTiles()) {
                if (data.networkData.isTileWithinBounds(tile.x, tile.y)) {
                    tiles.add(tile);
                }
            }
        }
        return tiles;
    }

    public static void severFullConnection(ServerSettlementData data, int bedTileX, int bedTileY) {
        AssignedRoomTilesManager manager = AssignedRoomTilesManager.get(data);
        manager.severConnection(bedTileX, bedTileY);
        HashSet<Point> naturalTiles = getNaturalRegionTiles(data, bedTileX, bedTileY);
        for (Point tile : naturalTiles) {
            manager.removeTileFromAnyOwner(tile.x, tile.y);
        }
    }

    public static void merge(SettlementRoom room) {
        try {
            ServerSettlementData data = room.data;
            AssignedRoomTilesManager manager = AssignedRoomTilesManager.get(data);
            Level level = room.getLevel();

            Field bedsField = SettlementRoom.class.getDeclaredField("beds");
            bedsField.setAccessible(true);
            Field roomTilesField = SettlementRoom.class.getDeclaredField("roomTiles");
            roomTilesField.setAccessible(true);
            Field roomPropertiesField = SettlementRoom.class.getDeclaredField("roomProperties");
            roomPropertiesField.setAccessible(true);
            Field furnitureTypesField = SettlementRoom.class.getDeclaredField("furnitureTypes");
            furnitureTypesField.setAccessible(true);
            Field happinessObjectsField = SettlementRoom.class.getDeclaredField("happinessObjects");
            happinessObjectsField.setAccessible(true);
            Field calculatedStatsField = SettlementRoom.class.getDeclaredField("calculatedStats");
            calculatedStatsField.setAccessible(true);
            Method calculateHappinessModifiers = SettlementRoom.class.getDeclaredMethod("calculateHappinessModifiers");
            calculateHappinessModifiers.setAccessible(true);

            @SuppressWarnings("unchecked")
            ArrayList<SettlementBed> initialBeds = (ArrayList<SettlementBed>) bedsField.get(room);

            HashSet<Point> visitedBedAnchors = new HashSet<>();
            HashSet<Point> unionedTiles = new HashSet<>();
            HashMap<Point, SettlementBed> bedsByAnchor = new HashMap<>();
            ArrayList<Point> queue = new ArrayList<>();
            for (SettlementBed bed : initialBeds) {
                queue.add(new Point(bed.tileX, bed.tileY));
            }

            while (!queue.isEmpty()) {
                Point anchor = queue.remove(queue.size() - 1);
                if (visitedBedAnchors.contains(anchor)) {
                    continue;
                }
                visitedBedAnchors.add(anchor);

                SettlementBed bed = data.addOrValidateBed(anchor.x, anchor.y, true);
                if (bed == null) {
                    continue;
                }
                bedsByAnchor.put(anchor, bed);

                HashSet<Point> naturalTiles = getNaturalRegionTiles(data, anchor.x, anchor.y);
                unionedTiles.addAll(naturalTiles);
                for (Point tile : naturalTiles) {
                    SettlementBed roommate = data.addOrValidateBed(tile.x, tile.y, true);
                    if (roommate != null) {
                        Point roommatePos = new Point(roommate.tileX, roommate.tileY);
                        if (!visitedBedAnchors.contains(roommatePos)) {
                            queue.add(roommatePos);
                        }
                    }
                    HashSet<Point> claimants = manager.getBedsForTile(tile.x, tile.y);
                    if (claimants != null) {
                        for (Point claimant : claimants) {
                            if (!visitedBedAnchors.contains(claimant)) {
                                queue.add(claimant);
                            }
                        }
                    }
                }

                HashSet<Point> extraTiles = manager.getExtraTiles(anchor.x, anchor.y);
                if (extraTiles != null) {
                    for (Point tile : extraTiles) {
                        unionedTiles.add(tile);
                        SettlementBed foreignBed = data.addOrValidateBed(tile.x, tile.y, true);
                        if (foreignBed != null) {
                            Point foreignAnchor = new Point(foreignBed.tileX, foreignBed.tileY);
                            if (!visitedBedAnchors.contains(foreignAnchor)) {
                                queue.add(foreignAnchor);
                            }
                        }
                        HashSet<Point> claimants = manager.getBedsForTile(tile.x, tile.y);
                        if (claimants != null) {
                            for (Point claimant : claimants) {
                                if (!visitedBedAnchors.contains(claimant)) {
                                    queue.add(claimant);
                                }
                            }
                        }
                    }
                }
            }

            ArrayList<SettlementBed> mergedBeds = new ArrayList<>(bedsByAnchor.values());

            HashMap<String, Integer> newRoomProperties = new HashMap<>();
            HashMap<String, Integer> newFurnitureTypes = new HashMap<>();
            ArrayList<HappinessObject> happinessObjectsInRoom = new ArrayList<>();
            int tileCount = 0;
            for (Point tile : unionedTiles) {
                tileCount++;
                for (int layer = 0; layer < ObjectLayerRegistry.getTotalLayers(); ++layer) {
                    GameObject object = level.getObject(layer, tile.x, tile.y);
                    for (String property : object.roomProperties) {
                        incrementCount(newRoomProperties, property);
                    }
                    if (object instanceof HappinessObject && object.isMultiTileMaster()) {
                        happinessObjectsInRoom.add((HappinessObject) object);
                    }
                    if (object instanceof RoomFurniture) {
                        String type = ((RoomFurniture) object).getFurnitureType();
                        if (type != null) {
                            incrementCount(newFurnitureTypes, type);
                        }
                    }
                }
                GameTile gameTile = level.getTile(tile.x, tile.y);
                for (String property : gameTile.roomProperties) {
                    incrementCount(newRoomProperties, property);
                }
                if (!gameTile.isFloor) {
                    incrementCount(newRoomProperties, "outsidefloor");
                }
            }
            newRoomProperties.put("size", tileCount);

            happinessObjectsInRoom.sort(new HappinessBonusComparator());
            mergedBeds.sort(new BedPositionComparator());
            HashMap<Integer, HappinessObject> newHappinessObjects = new HashMap<>();
            int happinessObjectIndex = 0;
            for (SettlementBed bed : mergedBeds) {
                if (happinessObjectIndex >= happinessObjectsInRoom.size()) {
                    break;
                }
                LevelSettler settler = bed.getSettler();
                if (settler == null) {
                    continue;
                }
                HappinessObject happinessObject = happinessObjectsInRoom.get(happinessObjectIndex++);
                newHappinessObjects.put(settler.mobUniqueID, happinessObject);
            }

            HashSet<SettlementRoom> discoveredRooms = new HashSet<>();
            for (Point anchor : visitedBedAnchors) {
                SettlementRoom bedRoom = data.rooms.getRoom(anchor.x, anchor.y);
                if (bedRoom != null) {
                    discoveredRooms.add(bedRoom);
                }
            }

            for (SettlementRoom targetRoom : discoveredRooms) {
                @SuppressWarnings("unchecked")
                ArrayList<SettlementBed> targetBeds = (ArrayList<SettlementBed>) bedsField.get(targetRoom);
                targetBeds.clear();
                targetBeds.addAll(mergedBeds);

                PointHashSet targetRoomTiles = (PointHashSet) roomTilesField.get(targetRoom);
                targetRoomTiles.clear();
                for (Point tile : unionedTiles) {
                    targetRoomTiles.add(tile.x, tile.y);
                }

                @SuppressWarnings("unchecked")
                HashMap<String, Integer> targetRoomProperties = (HashMap<String, Integer>) roomPropertiesField.get(targetRoom);
                Integer preservedDoors = targetRoomProperties.get("doors");
                Integer preservedWindows = targetRoomProperties.get("windows");
                targetRoomProperties.clear();
                targetRoomProperties.putAll(newRoomProperties);
                if (preservedDoors != null) {
                    targetRoomProperties.put("doors", preservedDoors);
                }
                if (preservedWindows != null) {
                    targetRoomProperties.put("windows", preservedWindows);
                }

                @SuppressWarnings("unchecked")
                HashMap<String, Integer> targetFurnitureTypes = (HashMap<String, Integer>) furnitureTypesField.get(targetRoom);
                targetFurnitureTypes.clear();
                targetFurnitureTypes.putAll(newFurnitureTypes);

                @SuppressWarnings("unchecked")
                HashMap<Integer, HappinessObject> targetHappinessObjects = (HashMap<Integer, HappinessObject>) happinessObjectsField.get(targetRoom);
                targetHappinessObjects.clear();
                targetHappinessObjects.putAll(newHappinessObjects);

                calculatedStatsField.setBoolean(targetRoom, true);
                calculateHappinessModifiers.invoke(targetRoom);
            }

            for (SettlementBed bed : mergedBeds) {
                LevelSettler settler = bed.getSettler();
                if (settler != null) {
                    settler.markRoomDirty();
                }
            }

            HashSet<Point> previousGroup = new HashSet<>();
            for (Point anchor : visitedBedAnchors) {
                HashSet<Point> stored = manager.getLastKnownGroup(anchor.x, anchor.y);
                if (stored != null) {
                    previousGroup.addAll(stored);
                }
            }
            for (Point anchor : visitedBedAnchors) {
                manager.setLastKnownGroup(anchor.x, anchor.y, new HashSet<>(visitedBedAnchors));
            }
            previousGroup.removeAll(visitedBedAnchors);
            for (Point departedAnchor : previousGroup) {
                data.rooms.recalculateStats(departedAnchor.x, departedAnchor.y);
            }
        } catch (ReflectiveOperationException e) {
            e.printStackTrace();
        }
    }
}