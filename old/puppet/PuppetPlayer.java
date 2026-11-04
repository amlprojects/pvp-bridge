package aml.pvpBridge.puppet;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class PuppetPlayer extends ServerPlayer {
    public Runnable fixStartingPosition = () -> {};

    public PuppetPlayer(MinecraftServer server, ServerLevel level, GameProfile gameProfile, ClientInformation cli) {
        super(server, level, gameProfile, cli);
    }

    public static PuppetPlayer create(MinecraftServer server, ServerLevel level, String name, Vec3 pos, double yaw, double pitch) {
        GameProfile gameProfile = new GameProfile(UUID.randomUUID(), name);

        PuppetPlayer puppet = new PuppetPlayer(server, level, gameProfile, ClientInformation.createDefault());
        puppet.fixStartingPosition = () -> puppet.snapTo(pos.x, pos.y, pos.z, (float) yaw, (float) pitch);

        FakeClientConnection conn = new FakeClientConnection(PacketFlow.SERVERBOUND);
        CommonListenerCookie cookie = new CommonListenerCookie(gameProfile, 0, puppet.clientInformation(), false);
        server.getPlayerList().placeNewPlayer(conn, puppet, cookie);

//        loadPlayerData(puppet);
        puppet.stopRiding(); // otherwise the created fake player will be on the vehicle
        puppet.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), (float) yaw, (float) pitch, true);
        puppet.setHealth(20.0F);
        puppet.unsetRemoved();
        Objects.requireNonNull(puppet.getAttribute(Attributes.STEP_HEIGHT)).setBaseValue(0.6F);
//        puppet.gameMode.changeGameModeForPlayer(gamemode);

        server.getPlayerList().broadcastAll(new ClientboundRotateHeadPacket(puppet, (byte) (puppet.yHeadRot * 256 / 360)), level.dimension());//instance.dimension);
        server.getPlayerList().broadcastAll(ClientboundEntityPositionSyncPacket.of(puppet), level.dimension());//instance.dimension);
//        //instance.world.getChunkManager(). updatePosition(instance);
//        puppet.entityData.set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7f); // show all model layers (incl. capes)
//        puppet.getAbilities().flying = flying;
        return puppet;
    }

    public static PuppetPlayer respawnFake(MinecraftServer server, ServerLevel level, GameProfile profile, ClientInformation cli) {
        return new PuppetPlayer(server, level, profile, cli);
    }

    @Override
    public void onEquipItem(final @NonNull EquipmentSlot slot, final @NonNull ItemStack previous, final @NonNull ItemStack stack) {
        if (!isUsingItem()) super.onEquipItem(slot, previous, stack);
    }

//    @Override
//    public void kill(ServerLevel level) {
//        kill(Messenger.s("Killed"));
//    }

    public void kill(Component reason)
    {
        shakeOff();

        if (reason.getContents() instanceof TranslatableContents text && text.getKey().equals("multiplayer.disconnect.duplicate_login")) {
            this.connection.onDisconnect(new DisconnectionDetails(reason));
        } else {
            this.level().getServer().schedule(new TickTask(this.level().getServer().getTickCount(), () -> {
                this.connection.onDisconnect(new DisconnectionDetails(reason));
            }));
        }
    }

    @Override
    public void tick()
    {
        if (this.level().getServer().getTickCount() % 10 == 0)
        {
            this.connection.resetPosition();
            this.level().getChunkSource().move(this);
        }
        try
        {
            super.tick();
            this.doTick();
        }
        catch (NullPointerException ignored)
        {
            // happens with that paper port thingy - not sure what that would fix, but hey
            // the game not gonna crash violently.
        }
    }

    @Override
    public boolean startRiding(@NonNull Entity entityToRide, boolean force, boolean sendEventAndTriggers) {
        if (super.startRiding(entityToRide, force, sendEventAndTriggers)) {
            // from ClientPacketListener.handleSetEntityPassengersPacket
            if (entityToRide instanceof AbstractBoat) {
                this.yRotO = entityToRide.getYRot();
                this.setYRot(entityToRide.getYRot());
                this.setYHeadRot(entityToRide.getYRot());
            }
            return true;
        } else {
            return false;
        }
    }

    private void shakeOff() {
        if (getVehicle() instanceof Player) stopRiding();
        for (Entity passenger : getIndirectPassengers())
        {
            if (passenger instanceof Player) passenger.stopRiding();
        }
    }

    @Override
    public void die(@NonNull DamageSource cause) {
        shakeOff();
        super.die(cause);
        setHealth(20);
        this.foodData = new FoodData();
        kill(this.getCombatTracker().getDeathMessage());
    }

    @Override
    public @NonNull String getIpAddress() {
        return "127.0.0.1";
    }

//    @Override
//    public boolean allowsListing() {
//        return CarpetSettings.allowListingFakePlayers;
//    }

    @Override
    public ServerPlayer teleport(@NonNull TeleportTransition serverLevel) {
        super.teleport(serverLevel);
        if (wonGame) {
            ServerboundClientCommandPacket p = new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN);
            connection.handleClientCommand(p);
        }

        // If above branch was taken, *this* has been removed and replaced, the new instance has been set
        // on 'our' connection (which is now theirs, but we still have a ref).
        if (connection.player.isChangingDimension()) {
            connection.player.hasChangedDimension();
        }
        return connection.player;
    }
}
