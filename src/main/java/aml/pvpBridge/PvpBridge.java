package aml.pvpBridge;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class PvpBridge implements ModInitializer {
    protected static MinecraftServer server;
    // public static final String MOD_ID = "pvpBridge";
    // public static final Logger LOGGER = Logger.getLogger(MOD_ID);

    private final HealthHUD hud = new HealthHUD();

    private PuppetBridge puppet;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> PvpBridge.server = server);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PvpBridge.server = null);

        ServerTickEvents.END_SERVER_TICK.register(this.hud::onEndServerTick);

        ServerTickEvents.START_SERVER_TICK.register((server) -> {
            if (this.puppet == null) return;
            puppet.applyInput(PuppetInput.builder()
                    .forward(true)
                    .yawDelta(10)
                    .attack(true)
                    // .jump(true)
                    .shift(true)
                    // .sprint(true)
                    .build());
        });

        // LOGGER.info("hello world");

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("spawnagent").executes(context -> {
                // deadlock, do not uncomment
                // server.execute(() -> {
                    String username = "PVPTestificate";
                    GameProfile gameProfile = new GameProfile(UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes(StandardCharsets.UTF_8)), username);
                    PuppetBridge.spawn(
                            server, server.getLevel(ServerLevel.OVERWORLD), gameProfile,
                            new Vec3(0, 90, 0), new Vec2(10, 50)
                    ).thenAcceptAsync(puppet -> {
                        this.puppet = puppet;
                    });
                // });

                context.getSource().sendSuccess(() -> Component.literal("Spawned a player (not yet)"), false);
                return 1;
            }));
        });
    }
}
