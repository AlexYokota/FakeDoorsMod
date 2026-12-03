package FakeDoors.modclass.patch;

import FakeDoors.modclass.object.FakeDoorRegistrar;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.level.gameObject.WallDoorObject;
import necesse.level.gameObject.WallObject;
import net.bytebuddy.asm.Advice;

@ModMethodPatch(target = WallDoorObject.class, name = "registerDoorPair", arguments = {String.class, WallObject.class, float.class, boolean.class, boolean.class})
public class WallDoorRegisterPatch {

    @Advice.OnMethodExit
    public static void onExit(@Advice.Argument(0) String stringIDPrefix, @Advice.Argument(1) WallObject wallObject, @Advice.Argument(2) float brokerValue, @Advice.Argument(3) boolean itemObtainable, @Advice.Argument(4) boolean itemCountInStats, @Advice.Return(readOnly = false) int[] result) {
        FakeDoorRegistrar.registerFakeDoorPair(stringIDPrefix, wallObject, brokerValue, itemObtainable, itemCountInStats, result);
    }
}