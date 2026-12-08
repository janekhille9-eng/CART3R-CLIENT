package cart3r.client;

import net.fabricmc.api.ClientModInitializer;

public class Cart3rClient implements ClientModInitializer {

    public static final String NAME = "CART3R CLIENT";
    public static final String VERSION = "1.0.0";

    @Override
    public void onInitializeClient() {

        System.out.println(" ");
        System.out.println("================================");
        System.out.println("       CART3R CLIENT");
        System.out.println("================================");
        System.out.println("Version: " + VERSION);
        System.out.println("Minecraft: 1.21.4");
        System.out.println("Status: INITIALIZED");
        System.out.println("================================");
        System.out.println(" ");
    }
}
