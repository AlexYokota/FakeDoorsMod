package FakeDoors.modclass.room;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.WeakHashMap;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;

public class AssignedRoomTilesManager {
    private static final WeakHashMap<ServerSettlementData, AssignedRoomTilesManager> instances = new WeakHashMap<>();

    private final HashMap<Point, HashSet<Point>> extraTilesByBed = new HashMap<>();
    private final HashMap<Point, HashSet<Point>> bedsByTile = new HashMap<>();
    private final HashMap<Point, HashSet<Point>> lastKnownGroupByBed = new HashMap<>();

    public static AssignedRoomTilesManager get(ServerSettlementData data) {
        return instances.computeIfAbsent(data, k -> new AssignedRoomTilesManager());
    }

    public HashSet<Point> getExtraTiles(int bedTileX, int bedTileY) {
        return this.extraTilesByBed.get(new Point(bedTileX, bedTileY));
    }

    public HashSet<Point> getBedsForTile(int tileX, int tileY) {
        return this.bedsByTile.get(new Point(tileX, tileY));
    }

    public HashSet<Point> getLastKnownGroup(int bedTileX, int bedTileY) {
        return this.lastKnownGroupByBed.get(new Point(bedTileX, bedTileY));
    }

    public void setLastKnownGroup(int bedTileX, int bedTileY, HashSet<Point> group) {
        this.lastKnownGroupByBed.put(new Point(bedTileX, bedTileY), group);
    }

    public boolean addTile(int bedTileX, int bedTileY, int tileX, int tileY) {
        Point bedPos = new Point(bedTileX, bedTileY);
        Point tilePos = new Point(tileX, tileY);
        HashSet<Point> tiles = this.extraTilesByBed.computeIfAbsent(bedPos, k -> new HashSet<>());
        boolean added = tiles.add(tilePos);
        if (added) {
            this.bedsByTile.computeIfAbsent(tilePos, k -> new HashSet<>()).add(bedPos);
        }
        return added;
    }

    public boolean removeTile(int bedTileX, int bedTileY, int tileX, int tileY) {
        Point bedPos = new Point(bedTileX, bedTileY);
        Point tilePos = new Point(tileX, tileY);
        HashSet<Point> tiles = this.extraTilesByBed.get(bedPos);
        if (tiles == null) {
            return false;
        }
        boolean removed = tiles.remove(tilePos);
        if (removed) {
            HashSet<Point> beds = this.bedsByTile.get(tilePos);
            if (beds != null) {
                beds.remove(bedPos);
                if (beds.isEmpty()) {
                    this.bedsByTile.remove(tilePos);
                }
            }
        }
        return removed;
    }

    public boolean removeTileFromAnyOwner(int tileX, int tileY) {
        Point tilePos = new Point(tileX, tileY);
        HashSet<Point> owners = this.bedsByTile.get(tilePos);
        if (owners == null || owners.isEmpty()) {
            return false;
        }
        boolean removedAny = false;
        for (Point ownerPos : new ArrayList<>(owners)) {
            HashSet<Point> tiles = this.extraTilesByBed.get(ownerPos);
            if (tiles != null && tiles.remove(tilePos)) {
                removedAny = true;
            }
        }
        this.bedsByTile.remove(tilePos);
        return removedAny;
    }

    public void severConnection(int bedTileX, int bedTileY) {
        Point bedPos = new Point(bedTileX, bedTileY);
        HashSet<Point> ownTiles = this.extraTilesByBed.remove(bedPos);
        if (ownTiles != null) {
            for (Point tile : ownTiles) {
                HashSet<Point> claimants = this.bedsByTile.get(tile);
                if (claimants != null) {
                    claimants.remove(bedPos);
                    if (claimants.isEmpty()) {
                        this.bedsByTile.remove(tile);
                    }
                }
            }
        }
        this.removeTileFromAnyOwner(bedTileX, bedTileY);
    }

    public int getTileCount(int bedTileX, int bedTileY) {
        HashSet<Point> tiles = this.extraTilesByBed.get(new Point(bedTileX, bedTileY));
        return tiles == null ? 0 : tiles.size();
    }

    public void addSaveData(SaveData save) {
        SaveData allSave = new SaveData("FAKEDOORS_ROOM_TILES");
        for (Map.Entry<Point, HashSet<Point>> entry : this.extraTilesByBed.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            SaveData bedSave = new SaveData("BED");
            bedSave.addPoint("bed", entry.getKey());
            for (Point tile : entry.getValue()) {
                SaveData tileSave = new SaveData("TILE");
                tileSave.addPoint("pos", tile);
                bedSave.addSaveData(tileSave);
            }
            allSave.addSaveData(bedSave);
        }
        save.addSaveData(allSave);
    }

    public void loadSaveData(LoadData save, int tileXOffset, int tileYOffset) {
        this.extraTilesByBed.clear();
        this.bedsByTile.clear();
        this.lastKnownGroupByBed.clear();
        LoadData allSave = save.getFirstLoadDataByName("FAKEDOORS_ROOM_TILES");
        if (allSave == null) {
            return;
        }
        for (LoadData bedSave : allSave.getLoadDataByName("BED")) {
            Point bedPos = bedSave.getPoint("bed", null, false);
            if (bedPos == null) {
                continue;
            }
            bedPos.translate(tileXOffset, tileYOffset);
            for (LoadData tileSave : bedSave.getLoadDataByName("TILE")) {
                Point tile = tileSave.getPoint("pos", null, false);
                if (tile == null) {
                    continue;
                }
                tile.translate(tileXOffset, tileYOffset);
                this.extraTilesByBed.computeIfAbsent(bedPos, k -> new HashSet<>()).add(tile);
                this.bedsByTile.computeIfAbsent(tile, k -> new HashSet<>()).add(bedPos);
            }
        }
    }
}