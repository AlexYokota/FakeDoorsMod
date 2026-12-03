package FakeDoors.modclass.ui;

import java.awt.Color;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.ui.ButtonTexture;

public class AdjustRoomIcon {
    private static ButtonTexture icon;

    public static ButtonTexture get() {
        if (icon == null) {
            icon = new ButtonTexture(GameTexture.fromFile("items/adjustroomicon"), Color.WHITE);
        }
        return icon;
    }
}