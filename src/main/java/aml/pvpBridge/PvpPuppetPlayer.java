package aml.pvpBridge;

import com.mojang.authlib.GameProfile;
import me.senseiwells.puppet.PuppetPlayers;
import net.casual.arcade.npc.FakePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.NonNull;

public class PvpPuppetPlayer extends FakePlayer {
    public PvpPuppetPlayer(@NonNull MinecraftServer server, @NonNull ServerLevel level, @NonNull GameProfile profile, @NonNull ClientInformation info) {
        super(server, level, profile, info);
    }

    @Override
    public @NonNull FakePlayer createRespawned(@NonNull MinecraftServer server, @NonNull ServerLevel level, @NonNull GameProfile profile, @NonNull ClientInformation info) {
        return new PvpPuppetPlayer(server, level, profile, info);
    }

    @Override
    public @NonNull AttributeSupplier createAttributeSupplier() {
        return Player.createAttributes().add(Attributes.FOLLOW_RANGE).build();
    }

    @Override
    protected void tryRespawnAfterDeath() {
        if (this.deathTime > 0) { // PuppetPlayers.config.puppetPlayerDeathDelay.ticks = 0
            super.tryRespawnAfterDeath();
            if (!PuppetPlayers.INSTANCE.getConfig().getRespawnPuppetPlayers()) {
                this.connection.disconnect(Component.literal("Killed"));
            }
        }
    }

    @Override
    public void aiStep() {
        this.connection.handlePlayerInput(new ServerboundPlayerInputPacket(this.getInput().getKeyPresses()));

        // if (this.isInWater() && this.getInput().getShift() && this.isAffectedByFluids()) {
        //     this.goDownInWater();
        // }
        //
        // if (this.getAbilities().flying) {
        //     int vertical = 0;
        //     if (this.getInput().getShift()) {
        //         vertical--;
        //     }
        //     if (this.getInput().getJump()) {
        //         vertical++;
        //     }
        //     if (vertical != 0) {
        //         float speed = vertical * this.getAbilities().getFlyingSpeed() * 3.0F;
        //         this.setDeltaMovement(this.getDeltaMovement().add(0.0, speed, 0.0));
        //     }
        // }

        super.aiStep();

        // if (this.onGround() && this.abilities.flying && !this.isSpectator) {
        //     this.abilities.flying = false
        //     this.onUpdateAbilities()
        // }
    }
}
