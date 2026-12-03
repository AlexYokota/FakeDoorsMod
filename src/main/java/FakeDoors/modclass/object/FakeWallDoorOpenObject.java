package FakeDoors.modclass.object;

import java.awt.Rectangle;
import java.util.List;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.registries.ObjectRegistry;
import necesse.engine.window.WindowManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawOptions.texture.SharedTextureDrawOptions;
import necesse.gfx.drawables.LevelSortedDrawable;
import necesse.gfx.drawables.OrderableDrawables;
import necesse.gfx.gameTexture.GameTextureSection;
import necesse.inventory.lootTable.LootTable;
import necesse.level.gameObject.ObjectHoverHitbox;
import necesse.level.gameObject.WallDoorObject;
import necesse.level.gameObject.WallObject;
import necesse.level.maps.Level;
import necesse.level.maps.light.GameLight;
import necesse.level.maps.regionSystem.RegionType;

public class FakeWallDoorOpenObject extends WallDoorObject {
    public FakeWallDoorOpenObject(WallObject wallObject, int counterID) {
        super(wallObject, counterID, true);
        this.regionType = RegionType.FENCE_GATE;
    }

    @Override
    public LootTable getLootTable(Level level, int layerID, int tileX, int tileY) {
        return ObjectRegistry.getObject(this.counterID).getLootTable(level, layerID, tileX, tileY);
    }

    @Override
    public void addDrawables(List<LevelSortedDrawable> list, OrderableDrawables tileList, Level level, int tileX, int tileY, TickManager tickManager, GameCamera camera, PlayerMob perspective) {
        int sortY;
        int drawX = camera.getTileDrawX(tileX);
        int drawY = camera.getTileDrawY(tileY);
        GameLight light = level.getLightLevelWall(tileX, tileY);
        int rotation = this.rotateTowardsAttachment(level, tileX, tileY);
        final SharedTextureDrawOptions options = new SharedTextureDrawOptions(WallObject.generatedWallTexture).addObjectDamageOverlay(this, level, tileX, tileY);
        float alpha = 1.0f;
        if (perspective != null) {
            Rectangle alphaRec = new Rectangle(tileX * 32 - 16, tileY * 32 - 48, 64, 80);
            if (perspective.getCollision().intersects(alphaRec)) {
                alpha = 0.5f;
            } else if (alphaRec.contains(camera.getX() + WindowManager.getWindow().mousePos().sceneX, camera.getY() + WindowManager.getWindow().mousePos().sceneY)) {
                alpha = 0.5f;
            }
        }
        boolean shouldMirror = this.shouldMirror(level, tileX, tileY, rotation);
        GameTextureSection wallTexture = this.wallObject.wallTexture;
        if (rotation == 0) {
            options.add(wallTexture.sprite(4, 0, 32, 128)).mirror(shouldMirror, false).alpha(alpha).light(light).pos(drawX, drawY - 96);
            if (this.wallObject.outlineTexture != null) {
                options.add(this.wallObject.outlineTexture.sprite(4, 0, 32, 128)).mirror(shouldMirror, false).alpha(alpha).light(light).pos(drawX, drawY - 96);
            }
            sortY = 20;
        } else if (rotation == 1) {
            if (shouldMirror) {
                if (level.getObject((int) tileX, (int) (tileY + 1)).isWall && !level.getObject((int) tileX, (int) (tileY + 1)).isDoor) {
                    drawY += 8;
                }
                drawY += 26;
            }
            options.add(wallTexture.sprite(6, 0, 32, 128)).alpha(alpha).light(light).pos(drawX, drawY - 96);
            if (this.wallObject.outlineTexture != null) {
                options.add(this.wallObject.outlineTexture.sprite(6, 0, 32, 128)).alpha(alpha).light(light).pos(drawX, drawY - 96);
            }
            sortY = shouldMirror ? 28 : 4;
        } else if (rotation == 2) {
            options.add(wallTexture.sprite(8, 0, 32, 128)).mirror(shouldMirror, false).alpha(alpha).light(light).pos(drawX, drawY - 96);
            if (this.wallObject.outlineTexture != null) {
                options.add(this.wallObject.outlineTexture.sprite(8, 0, 32, 128)).mirror(shouldMirror, false).alpha(alpha).light(light).pos(drawX, drawY - 96);
            }
            sortY = 20;
        } else {
            if (level.getObject((int) tileX, (int) (tileY + 1)).isWall && !level.getObject((int) tileX, (int) (tileY + 1)).isDoor) {
                drawY += 8;
            }
            if (shouldMirror) {
                drawY -= 26;
            }
            options.add(wallTexture.sprite(10, 0, 32, 128)).alpha(alpha).light(light).pos(drawX, drawY - 96);
            if (this.wallObject.outlineTexture != null) {
                options.add(this.wallObject.outlineTexture.sprite(10, 0, 32, 128)).alpha(alpha).light(light).pos(drawX, drawY - 96);
            }
            sortY = shouldMirror ? 4 : 28;
        }
        list.add(new LevelSortedDrawable(this, tileX, tileY) {
            @Override
            public int getSortY() {
                return sortY;
            }

            @Override
            public void draw(TickManager tickManager) {
                options.draw();
            }
        });
    }

    @Override
    public Rectangle getCollision(Level level, int x, int y, int rotation) {
        rotation = this.rotateTowardsAttachment(level, x, y, rotation);
        boolean shouldMirror = this.shouldMirror(level, x, y, rotation);
        if (rotation == 0) {
            if (shouldMirror) {
                return new Rectangle(x * 32, y * 32, 4, 32);
            }
            return new Rectangle(x * 32 + 28, y * 32, 4, 32);
        }
        if (rotation == 1) {
            if (shouldMirror) {
                return new Rectangle(x * 32, y * 32 + 28, 32, 4);
            }
            return new Rectangle(x * 32, y * 32, 32, 4);
        }
        if (rotation == 2) {
            if (shouldMirror) {
                return new Rectangle(x * 32 + 28, y * 32, 4, 32);
            }
            return new Rectangle(x * 32, y * 32, 4, 32);
        }
        if (shouldMirror) {
            return new Rectangle(x * 32, y * 32, 32, 4);
        }
        return new Rectangle(x * 32, y * 32 + 28, 32, 4);
    }

    @Override
    protected ObjectHoverHitbox getHoverHitbox(Level level, int layerID, int tileX, int tileY) {
        int rotation = this.rotateTowardsAttachment(level, tileX, tileY);
        if (rotation == 2) {
            return new ObjectHoverHitbox(layerID, tileX, tileY, 0, -16, 32, 48);
        }
        return super.getHoverHitbox(level, layerID, tileX, tileY);
    }
}