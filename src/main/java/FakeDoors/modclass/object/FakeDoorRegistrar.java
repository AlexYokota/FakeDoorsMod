package FakeDoors.modclass.object;

import java.util.ArrayList;
import necesse.engine.registries.ObjectRegistry;
import necesse.level.gameObject.GameObject;
import necesse.level.gameObject.WallObject;

public class FakeDoorRegistrar {

    public static class FakeDoorEntry {
        public final String fakeClosedStringID;
        public final String vanillaClosedStringID;

        public FakeDoorEntry(String fakeClosedStringID, String vanillaClosedStringID) {
            this.fakeClosedStringID = fakeClosedStringID;
            this.vanillaClosedStringID = vanillaClosedStringID;
        }
    }

    public static final ArrayList<FakeDoorEntry> REGISTERED = new ArrayList<>();

    public static void registerFakeDoorPair(String stringIDPrefix, WallObject wallObject, float brokerValue, boolean itemObtainable, boolean itemCountInStats, int[] result) {
        int vanillaClosedID = result[0];
        GameObject vanillaClosed = ObjectRegistry.getObject(vanillaClosedID);

        String fakeClosedStringID = "fake" + stringIDPrefix;
        String fakeOpenStringID = fakeClosedStringID + "open";

        FakeWallDoorObject fakeClosed = new FakeWallDoorObject(wallObject, 0, false, vanillaClosed);
        int fakeClosedID = ObjectRegistry.registerObject(fakeClosedStringID, fakeClosed, brokerValue, itemObtainable, itemCountInStats, new String[0]);

        FakeWallDoorOpenObject fakeOpen = new FakeWallDoorOpenObject(wallObject, fakeClosedID);
        int fakeOpenID = ObjectRegistry.registerObject(fakeOpenStringID, fakeOpen, 0.0f, false);

        fakeClosed.counterID = fakeOpenID;

        REGISTERED.add(new FakeDoorEntry(fakeClosedStringID, vanillaClosed.getStringID()));
    }
}