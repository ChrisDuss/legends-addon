package legends.ultra.cool.addons.mixin.client;

import legends.ultra.cool.addons.LegendsAddon;
import net.minecraft.client.Options;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import it.unimi.dsi.fastutil.objects.Object2FloatMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SoundEngine.class)
public class SystemAudioMixin {
    private static final Identifier TARGET_SOUND_ID = Identifier.fromNamespaceAndPath(LegendsAddon.MOD_ID, "ui.sync");
    private static final float TARGET_GAIN = 8.0f;

    @Shadow
    @Final
    private Options options;

    @Shadow
    @Final
    private Object2FloatMap<SoundSource> gainBySource;

    @Redirect(
            method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"
            )
    )
    private float legends$boostTargetSound(SoundEngine soundSystem, float volume, SoundSource category, SoundInstance soundInstance) {
        if (TARGET_SOUND_ID.equals(soundInstance.getIdentifier())) {
            return TARGET_GAIN * Mth.clamp(options.getFinalSoundSourceVolume(SoundSource.MASTER), 0.0f, 1.0f) * gainBySource.getFloat(SoundSource.MASTER);
        }

        return Mth.clamp(volume, 0.0f, 1.0f) * Mth.clamp(options.getFinalSoundSourceVolume(category), 0.0f, 1.0f) * gainBySource.getFloat(category);
    }
}
