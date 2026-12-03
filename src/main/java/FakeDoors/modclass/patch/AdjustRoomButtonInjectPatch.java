package FakeDoors.modclass.patch;

import java.util.List;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.gfx.forms.components.FormContentBox;
import necesse.gfx.forms.components.FormFlow;
import necesse.gfx.forms.presets.containerComponent.settlement.SettlementSettlersForm;
import necesse.inventory.container.settlement.data.SettlementSettlerData;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = SettlementSettlersForm.class, name = "addSettlers", arguments = {FormFlow.class, List.class})
public class AdjustRoomButtonInjectPatch {

    @Advice.OnMethodExit
    public static void onExit(@Advice.This SettlementSettlersForm<?> form, @Advice.Argument(1) List<SettlementSettlerData> list, @Advice.FieldValue("settlersContent") FormContentBox settlersContent) {
        AdjustRoomButtonInjectLogic.apply(form, list, settlersContent);
    }
}