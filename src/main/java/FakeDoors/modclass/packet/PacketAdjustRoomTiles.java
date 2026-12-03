package FakeDoors.modclass.packet;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import FakeDoors.modclass.room.AssignedRoomTilesManager;
import FakeDoors.modclass.room.RoomStatsMerger;
import FakeDoors.modclass.room.RoomTilesSnapshotUtil;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;
import necesse.level.maps.levelData.settlementData.SettlementBed;

public class PacketAdjustRoomTiles extends Packet {
    public final int levelIdentifierHashCode;
    public final int bedTileX;
    public final int bedTileY;
    public final int[] tileXs;
    public final int[] tileYs;
    public final boolean add;
    public final int sequence;

    public PacketAdjustRoomTiles(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.levelIdentifierHashCode = reader.getNextInt();
        this.bedTileX = reader.getNextInt();
        this.bedTileY = reader.getNextInt();
        int count = reader.getNextInt();
        this.tileXs = new int[count];
        this.tileYs = new int[count];
        for (int i = 0; i < count; i++) {
            this.tileXs[i] = reader.getNextInt();
            this.tileYs[i] = reader.getNextInt();
        }
        this.add = reader.getNextBoolean();
        this.sequence = reader.getNextInt();
    }

    public PacketAdjustRoomTiles(Level level, int bedTileX, int bedTileY, int[] tileXs, int[] tileYs, boolean add, int sequence) {
        this.levelIdentifierHashCode = level.getIdentifierHashCode();
        this.bedTileX = bedTileX;
        this.bedTileY = bedTileY;
        this.tileXs = tileXs;
        this.tileYs = tileYs;
        this.add = add;
        this.sequence = sequence;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(this.levelIdentifierHashCode);
        writer.putNextInt(this.bedTileX);
        writer.putNextInt(this.bedTileY);
        writer.putNextInt(this.tileXs.length);
        for (int i = 0; i < this.tileXs.length; i++) {
            writer.putNextInt(this.tileXs[i]);
            writer.putNextInt(this.tileYs[i]);
        }
        writer.putNextBoolean(this.add);
        writer.putNextInt(this.sequence);
    }

    private static boolean isAdjacentToAny(Point tile, HashSet<Point> tiles) {
        if (tiles.contains(tile)) {
            return true;
        }
        return tiles.contains(new Point(tile.x - 1, tile.y))
                || tiles.contains(new Point(tile.x + 1, tile.y))
                || tiles.contains(new Point(tile.x, tile.y - 1))
                || tiles.contains(new Point(tile.x, tile.y + 1));
    }

    private static HashSet<Point> filterConnectedTiles(HashSet<Point> existingTiles, HashSet<Point> batch) {
        HashSet<Point> accepted = new HashSet<>();
        ArrayList<Point> queue = new ArrayList<>();
        for (Point tile : batch) {
            if (isAdjacentToAny(tile, existingTiles)) {
                queue.add(tile);
            }
        }
        while (!queue.isEmpty()) {
            Point tile = queue.remove(queue.size() - 1);
            if (accepted.contains(tile)) {
                continue;
            }
            accepted.add(tile);
            Point[] neighbors = new Point[]{
                    new Point(tile.x - 1, tile.y),
                    new Point(tile.x + 1, tile.y),
                    new Point(tile.x, tile.y - 1),
                    new Point(tile.x, tile.y + 1)
            };
            for (Point neighbor : neighbors) {
                if (batch.contains(neighbor) && !accepted.contains(neighbor)) {
                    queue.add(neighbor);
                }
            }
        }
        return accepted;
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        Level level = server.world.getLevel(client);
        if (level == null || level.getIdentifierHashCode() != this.levelIdentifierHashCode) {
            return;
        }
        ServerSettlementData serverData = SettlementsWorldData.getSettlementsData(server).getServerDataAtTile(level.getIdentifier(), this.bedTileX, this.bedTileY);
        if (serverData == null) {
            return;
        }
        if (!serverData.networkData.doesClientHaveAccess(client)) {
            return;
        }
        if (!SettlementBed.isValidBed(level, this.bedTileX, this.bedTileY)) {
            return;
        }
        AssignedRoomTilesManager manager = AssignedRoomTilesManager.get(serverData);

        if (this.add) {
            HashSet<Point> existingTiles = new HashSet<>(RoomTilesSnapshotUtil.buildSnapshot(serverData, this.bedTileX, this.bedTileY));
            HashSet<Point> batch = new HashSet<>();
            for (int i = 0; i < this.tileXs.length; i++) {
                batch.add(new Point(this.tileXs[i], this.tileYs[i]));
            }
            HashSet<Point> accepted = filterConnectedTiles(existingTiles, batch);
            for (Point tile : accepted) {
                manager.addTile(this.bedTileX, this.bedTileY, tile.x, tile.y);
            }
            if (accepted.size() < batch.size()) {
                ArrayList<Point> rejected = new ArrayList<>();
                for (Point tile : batch) {
                    if (!accepted.contains(tile)) {
                        rejected.add(tile);
                    }
                }
                client.sendPacket(new PacketRoomTilesRejected(level, this.bedTileX, this.bedTileY, this.sequence, rejected));
            }
        } else {
            for (int i = 0; i < this.tileXs.length; i++) {
                if (SettlementBed.isValidBed(level, this.tileXs[i], this.tileYs[i])) {
                    RoomStatsMerger.severFullConnection(serverData, this.tileXs[i], this.tileYs[i]);
                } else {
                    manager.removeTileFromAnyOwner(this.tileXs[i], this.tileYs[i]);
                }
            }
        }

        serverData.rooms.recalculateStats(this.bedTileX, this.bedTileY);
        List<Point> tiles = RoomTilesSnapshotUtil.buildSnapshot(serverData, this.bedTileX, this.bedTileY);
        client.sendPacket(new PacketRoomTilesSnapshot(level, this.bedTileX, this.bedTileY, this.sequence, tiles));
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}