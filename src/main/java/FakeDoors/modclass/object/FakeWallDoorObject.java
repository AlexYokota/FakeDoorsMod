package FakeDoors.modclass.object;

import java.io.File;
import java.io.IOException;
import necesse.engine.GlobalData;
import necesse.engine.localization.message.GameMessage;
import necesse.engine.localization.message.StaticMessage;
import necesse.engine.util.GameUtils;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.gameTexture.MergeFunction;
import necesse.gfx.res.ResourceEncoder;
import necesse.level.gameObject.GameObject;
import necesse.level.gameObject.WallDoorObject;
import necesse.level.gameObject.WallObject;
import necesse.level.maps.regionSystem.RegionType;

public class FakeWallDoorObject extends WallDoorObject {
    private final GameObject vanillaDoor;

    public FakeWallDoorObject(WallObject wallObject, int counterID, boolean isOpen, GameObject vanillaDoor) {
        super(wallObject, counterID, isOpen);
        this.regionType = RegionType.FENCE_GATE;
        this.vanillaDoor = vanillaDoor;
    }

    @Override
    public GameMessage getNewLocalization() {
        return new StaticMessage("Fake " + this.vanillaDoor.getNewLocalization().translate());
    }

    @Override
    public GameTexture generateItemTexture() {
        GameTexture base = loadIndependentTexture("items/" + this.vanillaDoor.getStringID());
        if (base == null) {
            return this.vanillaDoor.generateItemTexture();
        }
        GameTexture badge = loadIndependentTexture("items/fakedoorbadge");
        if (badge != null) {
            base.merge(badge, 0, 0, MergeFunction.NORMAL);
        }
        return base;
    }

    private static GameTexture loadIndependentTexture(String path) {
        String file = GameUtils.formatFileExtension(path, "png");
        try {
            File outsideFile = new File(GlobalData.rootPath() + "res/" + file);
            byte[] inputBytes = outsideFile.exists() ? GameUtils.loadByteFile(outsideFile) : ResourceEncoder.getResourceBytes(file);
            return new GameTexture(file + " fakedoor", inputBytes);
        } catch (IOException e) {
            return null;
        }
    }
}