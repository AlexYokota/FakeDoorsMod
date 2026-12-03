package FakeDoors.modclass.patch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import FakeDoors.modclass.tool.AdjustRoomTilesGameTool;
import FakeDoors.modclass.ui.AdjustRoomIcon;
import necesse.engine.gameTool.GameToolManager;
import necesse.engine.localization.message.GameMessage;
import necesse.engine.localization.message.StaticMessage;
import necesse.gfx.forms.components.FormComponent;
import necesse.gfx.forms.components.FormContentBox;
import necesse.gfx.forms.components.FormContentIconButton;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.presets.containerComponent.settlement.SettlementSettlersForm;
import necesse.gfx.ui.ButtonColor;
import necesse.inventory.container.settlement.data.SettlementSettlerData;

public class AdjustRoomButtonInjectLogic {

    public static void apply(SettlementSettlersForm<?> form, List<SettlementSettlerData> list, FormContentBox settlersContent) {
        int buttonX = settlersContent.getWidth() - 24 - settlersContent.getScrollBarWidth() - 2;
        int assignBedX = buttonX - 48;

        ArrayList<FormContentIconButton> assignBedButtons = new ArrayList<>();
        for (FormComponent component : settlersContent.getComponents()) {
            if (component instanceof FormContentIconButton) {
                FormContentIconButton button = (FormContentIconButton) component;
                if (button.getX() == assignBedX) {
                    assignBedButtons.add(button);
                }
            }
        }
        assignBedButtons.sort(Comparator.comparingInt(FormContentIconButton::getY));

        if (assignBedButtons.size() != list.size()) {
            return;
        }

        for (int i = 0; i < list.size(); i++) {
            FormContentIconButton existing = assignBedButtons.get(i);
            SettlementSettlerData data = list.get(i);
            ButtonColor color = data.bedPosition == null ? ButtonColor.RED : ButtonColor.BASE;
            FormContentIconButton adjustButton = settlersContent.addComponent(new FormContentIconButton(existing.getX() - 72, existing.getY(), FormInputSize.SIZE_24, color, AdjustRoomIcon.get(), new GameMessage[]{new StaticMessage("Adjust room")}));
            adjustButton.onClicked(e -> {
                if (data.bedPosition == null) {
                    return;
                }
                GameToolManager.clearGameTools(form);
                AdjustRoomTilesGameTool tool = new AdjustRoomTilesGameTool(data.bedPosition.x, data.bedPosition.y);
                GameToolManager.setGameTool(tool, form);
            });
        }
    }
}