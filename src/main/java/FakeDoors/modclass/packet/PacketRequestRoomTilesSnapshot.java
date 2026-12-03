package FakeDoors.modclass.packet;

import java.awt.Point;
import java.util.List;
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

public class PacketRequestRoomTilesSnapshot extends Packet {
    public final int levelIdentifierHashCode;
    public final int bedTileX;
    public final int bedTileY;
    public final int sequence;

    public PacketRequestRoomTilesSnapshot(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.levelIdentifierHashCode = reader.getNextInt();
        this.bedTileX = reader.getNextInt();
        this.bedTileY = reader.getNextInt();
        this.sequence = reader.getNextInt();
    }

    public PacketRequestRoomTilesSnapshot(Level level, int bedTileX, int bedTileY, int sequence) {
        this.levelIdentifierHashCode = level.getIdentifierHashCode();
        this.bedTileX = bedTileX;
        this.bedTileY = bedTileY;
        this.sequence = sequence;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(this.levelIdentifierHashCode);
        writer.putNextInt(this.bedTileX);
        writer.putNextInt(this.bedTileY);
        writer.putNextInt(this.sequence);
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
        List<Point> tiles = RoomTilesSnapshotUtil.buildSnapshot(serverData, this.bedTileX, this.bedTileY);
        client.sendPacket(new PacketRoomTilesSnapshot(level, this.bedTileX, this.bedTileY, this.sequence, tiles));
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}