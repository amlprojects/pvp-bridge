package aml.pvpBridge.mixin;

import com.mojang.authlib.GameProfile;
import net.casual.arcade.npc.FakePlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(targets = "net.casual.arcade.npc.FakePlayer")
public abstract class FakePlayerMixin extends Player {

    public FakePlayerMixin(Level level, GameProfile gameProfile) {
        super(level, gameProfile);
    }

    private static float calculateImpulse(boolean positive, boolean negative) {
        if (positive == negative) return 0.0F;
        return positive ? 1.0F : -1.0F;
    }

    /**
     * @author
     * @reason
     */
    @Overwrite
    public void aiStep() {
        FakePlayer self = (FakePlayer) (Object) this;
        if (!self.isAlive()) return;

        self.connection.handlePlayerInput(new ServerboundPlayerInputPacket(self.getInput().getKeyPresses()));

        float forward = calculateImpulse(self.getInput().getForward(), self.getInput().getBackward());
        float strafe = calculateImpulse(self.getInput().getLeft(), self.getInput().getRight());
        self.xxa = strafe;
        self.zza = forward;

        if (self.getInput().getSprint() && forward > 0.0F) {
            self.setSprinting(true);
        } else if (forward <= 0.0F || self.getInput().getShift()) {
            self.setSprinting(false);
        }

        if (self.isInWater() && self.getInput().getShift() && self.isAffectedByFluids()) {
            self.goDownInWater();
        }
        super.aiStep();
    }


}