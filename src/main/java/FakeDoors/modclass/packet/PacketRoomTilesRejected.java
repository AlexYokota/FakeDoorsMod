package FakeDoors.modclass.packet;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import FakeDoors.modclass.tool.AdjustRoomTilesGameTool;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.level.maps.Level;

public class PacketRoomTilesRejected extends Packet {
    public final int levelIdentifierHashCode;
    public final int bedTileX;
    public final int bedTileY;
    public final int sequence;
    public final int[] tileXs;
    public final int[] tileYs;

    public PacketRoomTilesRejected(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.levelIdentifierHashCode = reader.getNextInt();
        this.bedTileX = reader.getNextInt();
        this.bedTileY = reader.getNextInt();
        this.sequence = reader.getNextInt();
        int count = reader.getNextInt();
        this.tileXs = new int[count];
        this.tileYs = new int[count];
        for (int i = 0; i < count; i++) {
            this.tileXs[i] = reader.getNextInt();
            this.tileYs[i] = reader.getNextInt();
        }
    }

    public PacketRoomTilesRejected(Level level, int bedTileX, int bedTileY, int sequence, List<Point> tiles) {
        this.levelIdentifierHashCode = level.getIdentifierHashCode();
        this.bedTileX = bedTileX;
        this.bedTileY = bedTileY;
        this.sequence = sequence;
        this.tileXs = new int[tiles.size()];
        this.tileYs = new int[tiles.size()];
        for (int i = 0; i < tiles.size(); i++) {
            Point tile = tiles.get(i);
            this.tileXs[i] = tile.x;
            this.tileYs[i] = tile.y;
        }
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(this.levelIdentifierHashCode);
        writer.putNextInt(this.bedTileX);
        writer.putNextInt(this.bedTileY);
        writer.putNextInt(this.sequence);
        writer.putNextInt(this.tileXs.length);
        for (int i = 0; i < this.tileXs.length; i++) {
            writer.putNextInt(this.tileXs[i]);
            writer.putNextInt(this.tileYs[i]);
        }
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
        ArrayList<Point> tiles = new ArrayList<>();
        for (int i = 0; i < this.tileXs.length; i++) {
            tiles.add(new Point(this.tileXs[i], this.tileYs[i]));
        }
        AdjustRoomTilesGameTool.receiveRejectedTiles(this.levelIdentifierHashCode, this.bedTileX, this.bedTileY, this.sequence, tiles);
    }
}