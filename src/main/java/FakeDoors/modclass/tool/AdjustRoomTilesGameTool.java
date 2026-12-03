package FakeDoors.modclass.tool;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import FakeDoors.modclass.packet.PacketAdjustRoomTiles;
import FakeDoors.modclass.packet.PacketRequestRoomTilesSnapshot;
import FakeDoors.modclass.packet.PacketRoomTilesRejected;
import necesse.engine.GlobalData;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.gameTool.GameTool;
import necesse.engine.gameTool.GameToolManager;
import necesse.engine.input.Control;
import necesse.engine.input.InputEvent;
import necesse.engine.state.MainGame;
import necesse.engine.util.GameMath;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.Renderer;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawables.SortedDrawable;
import necesse.gfx.forms.presets.containerComponent.SelectedSettlersHandler;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.gameTooltips.InputTooltip;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.gfx.ui.HUD;
import necesse.level.maps.Level;
import necesse.level.maps.hudManager.HudDrawElement;

public class AdjustRoomTilesGameTool implements GameTool {

    private static AdjustRoomTilesGameTool activeInstance;

    private final int bedTileX;
    private final int bedTileY;

    private final HashSet<Point> roomTiles = new HashSet<>();
    private final HashSet<Point> rejectedTiles = new HashSet<>();
    private int latestSentSequence = 0;

    private boolean dragging;
    private boolean removing;
    private int dragStartTileX;
    private int dragStartTileY;
    private HudDrawElement hudElement;

    public AdjustRoomTilesGameTool(int bedTileX, int bedTileY) {
        this.bedTileX = bedTileX;
        this.bedTileY = bedTileY;
    }

    public Level getLevel() {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return null;
        }
        return ((MainGame) GlobalData.getCurrentState()).getClient().getLevel();
    }

    public static void receiveSnapshot(int levelIdentifierHashCode, int bedTileX, int bedTileY, int sequence, List<Point> tiles) {
        AdjustRoomTilesGameTool instance = activeInstance;
        if (instance == null) {
            return;
        }
        if (instance.bedTileX != bedTileX || instance.bedTileY != bedTileY) {
            return;
        }
        if (sequence != instance.latestSentSequence) {
            return;
        }
        Level level = instance.getLevel();
        if (level == null || level.getIdentifierHashCode() != levelIdentifierHashCode) {
            return;
        }
        synchronized (instance.roomTiles) {
            instance.roomTiles.clear();
            instance.roomTiles.addAll(tiles);
        }
    }

    public static void receiveRejectedTiles(int levelIdentifierHashCode, int bedTileX, int bedTileY, int sequence, List<Point> tiles) {
        AdjustRoomTilesGameTool instance = activeInstance;
        if (instance == null) {
            return;
        }
        if (instance.bedTileX != bedTileX || instance.bedTileY != bedTileY) {
            return;
        }
        if (sequence != instance.latestSentSequence) {
            return;
        }
        Level level = instance.getLevel();
        if (level == null || level.getIdentifierHashCode() != levelIdentifierHashCode) {
            return;
        }
        synchronized (instance.rejectedTiles) {
            instance.rejectedTiles.clear();
            instance.rejectedTiles.addAll(tiles);
        }
    }

    @Override
    public void init() {
        Level level = this.getLevel();
        if (level == null) {
            GameToolManager.clearGameTool(this);
            return;
        }
        if (this.hudElement != null) {
            this.hudElement.remove();
        }
        activeInstance = this;
        synchronized (this.roomTiles) {
            this.roomTiles.clear();
        }
        this.hudElement = new HudDrawElement() {
            @Override
            public void addDrawables(List<SortedDrawable> list, GameCamera camera, PlayerMob perspective) {
                ArrayList<Point> overlayTiles;
                synchronized (AdjustRoomTilesGameTool.this.roomTiles) {
                    overlayTiles = new ArrayList<>(AdjustRoomTilesGameTool.this.roomTiles);
                }
                for (Point tile : overlayTiles) {
                    int drawX = camera.getTileDrawX(tile.x);
                    int drawY = camera.getTileDrawY(tile.y);
                    list.add(new SortedDrawable() {
                        @Override
                        public int getPriority() {
                            return Integer.MIN_VALUE;
                        }

                        @Override
                        public void draw(TickManager tickManager) {
                            Renderer.initQuadDraw(32, 32)
                                    .color(0.6f, 0.0f, 0.9f, 0.35f)
                                    .draw(drawX, drawY);
                        }
                    });
                }
                ArrayList<Point> rejectedOverlayTiles;
                synchronized (AdjustRoomTilesGameTool.this.rejectedTiles) {
                    rejectedOverlayTiles = new ArrayList<>(AdjustRoomTilesGameTool.this.rejectedTiles);
                }
                for (Point tile : rejectedOverlayTiles) {
                    int drawX = camera.getTileDrawX(tile.x);
                    int drawY = camera.getTileDrawY(tile.y);
                    list.add(new SortedDrawable() {
                        @Override
                        public int getPriority() {
                            return Integer.MIN_VALUE;
                        }

                        @Override
                        public void draw(TickManager tickManager) {
                            Renderer.initQuadDraw(32, 32)
                                    .color(1.0f, 0.0f, 0.0f, 0.45f)
                                    .draw(drawX, drawY);
                        }
                    });
                }
                if (!AdjustRoomTilesGameTool.this.dragging) {
                    return;
                }
                int endTileX = GameMath.getTileCoordinate(AdjustRoomTilesGameTool.this.getMouseX());
                int endTileY = GameMath.getTileCoordinate(AdjustRoomTilesGameTool.this.getMouseY());
                int minX = Math.min(AdjustRoomTilesGameTool.this.dragStartTileX, endTileX);
                int minY = Math.min(AdjustRoomTilesGameTool.this.dragStartTileY, endTileY);
                int maxX = Math.max(AdjustRoomTilesGameTool.this.dragStartTileX, endTileX);
                int maxY = Math.max(AdjustRoomTilesGameTool.this.dragStartTileY, endTileY);
                float red = AdjustRoomTilesGameTool.this.removing ? 1.0f : 0.0f;
                float green = AdjustRoomTilesGameTool.this.removing ? 0.0f : 1.0f;
                list.add(new SortedDrawable() {
                    @Override
                    public int getPriority() {
                        return Integer.MIN_VALUE;
                    }

                    @Override
                    public void draw(TickManager tickManager) {
                        Renderer.initQuadDraw((maxX - minX + 1) * 32, (maxY - minY + 1) * 32)
                                .color(red, green, 0.0f, 0.25f)
                                .draw(camera.getTileDrawX(minX), camera.getTileDrawY(minY));
                        HUD.tileBoundOptions(camera, minX, minY, maxX, maxY).draw();
                    }
                });
            }
        };
        level.hudManager.addElement(this.hudElement);
        level.getClient().network.sendPacket(new PacketRequestRoomTilesSnapshot(level, this.bedTileX, this.bedTileY, ++this.latestSentSequence));
    }

    @Override
    public boolean inputEvent(InputEvent event) {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return false;
        }
        if (((MainGame) GlobalData.getCurrentState()).formManager.isMouseOver(event)) {
            return false;
        }
        if (event.getID() == -100) {
            Level level = this.getLevel();
            if (level == null) {
                return true;
            }
            if (event.state) {
                this.dragging = true;
                this.removing = SelectedSettlersHandler.isShiftDown();
                this.dragStartTileX = GameMath.getTileCoordinate(this.getMouseX());
                this.dragStartTileY = GameMath.getTileCoordinate(this.getMouseY());
                synchronized (this.rejectedTiles) {
                    this.rejectedTiles.clear();
                }
            } else if (this.dragging) {
                this.dragging = false;
                int endTileX = GameMath.getTileCoordinate(this.getMouseX());
                int endTileY = GameMath.getTileCoordinate(this.getMouseY());
                int minX = Math.min(this.dragStartTileX, endTileX);
                int minY = Math.min(this.dragStartTileY, endTileY);
                int maxX = Math.max(this.dragStartTileX, endTileX);
                int maxY = Math.max(this.dragStartTileY, endTileY);
                ArrayList<Integer> tileXs = new ArrayList<>();
                ArrayList<Integer> tileYs = new ArrayList<>();
                for (int tx = minX; tx <= maxX; ++tx) {
                    for (int ty = minY; ty <= maxY; ++ty) {
                        tileXs.add(tx);
                        tileYs.add(ty);
                    }
                }
                int[] tileXsArray = new int[tileXs.size()];
                int[] tileYsArray = new int[tileYs.size()];
                for (int i = 0; i < tileXs.size(); i++) {
                    tileXsArray[i] = tileXs.get(i);
                    tileYsArray[i] = tileYs.get(i);
                }
                level.getClient().network.sendPacket(new PacketAdjustRoomTiles(level, this.bedTileX, this.bedTileY, tileXsArray, tileYsArray, !this.removing, ++this.latestSentSequence));
                level.getClient().network.sendPacket(new PacketRequestRoomTilesSnapshot(level, this.bedTileX, this.bedTileY, ++this.latestSentSequence));
            }
            return true;
        }
        if (event.getID() == -99) {
            if (!event.state) {
                GameToolManager.clearGameTool(this);
            }
            return true;
        }
        return false;
    }

    @Override
    public void isCancelled() {
        this.cleanup();
    }

    @Override
    public void isCleared() {
        this.cleanup();
    }

    @Override
    public GameTooltips getTooltips() {
        ListGameTooltips list = new ListGameTooltips();
        list.add(new InputTooltip(Control.MOUSE1, "Add area to room"));
        list.add(new InputTooltip("Shift", Control.MOUSE1, "Remove area from room"));
        return list;
    }

    private void cleanup() {
        if (this.hudElement != null) {
            this.hudElement.remove();
        }
        if (activeInstance == this) {
            activeInstance = null;
        }
        synchronized (this.roomTiles) {
            this.roomTiles.clear();
        }
        synchronized (this.rejectedTiles) {
            this.rejectedTiles.clear();
        }
    }
}