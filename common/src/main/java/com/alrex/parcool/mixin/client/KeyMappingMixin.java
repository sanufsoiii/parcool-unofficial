package com.alrex.parcool.mixin.client;

import com.alrex.parcool.platform.PlatformServices;
import com.alrex.parcool.compat.IKeyMappingDuck;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/** Implements {@link IKeyMappingDuck} by shadowing {@code KeyMapping#key}. */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin implements IKeyMappingDuck {

    @Shadow
    private InputConstants.Key key;

    @Shadow
    private int clickCount;

    @Shadow
    @Final
    private static Map<String, KeyMapping> ALL;

    @Override
    public InputConstants.Key parcool$getKey() {
        return this.key;
    }

    @Override
    public void parcool$incrementClickCount() {
        this.clickCount++;
    }

    /*
     * --------------------------------------------------------------------------------------------
     * Fabric: make one physical key drive every mapping bound to it, like NeoForge does.
     *
     * Vanilla 1.21.1's KeyMapping.MAP is a Map<Key, KeyMapping>: set()/click() look the key up and
     * only update the one mapping that won the slot. Registering ParCool's bindings therefore makes
     * them steal the slot from key.use/key.jump/etc, and a binding added later in Controls can steal
     * it from them again. Handing the slot back to vanilla (FabricClientKeyBindingHelper) repairs
     * vanilla, but still only one binding per key ever sees set()/click().
     *
     * On NeoForge MAP is a KeyMappingLookup and the patched set()/click() already visit every
     * mapping. These two injections reproduce exactly that behaviour when the loader has the vanilla
     * single-owner table, and do nothing on NeoForge.
     * -------------------------------------------------------------------------------------------- */

    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void parcool$setEverySharedMapping(InputConstants.Key key, boolean down, CallbackInfo ci) {
        if (!PlatformServices.get().hasSingleKeyMappingTable()) return;
        for (KeyMapping mapping : ALL.values()) {
            if (mapping != null && ((IKeyMappingDuck) mapping).parcool$getKey().equals(key)) {
                mapping.setDown(down);
            }
        }
        ci.cancel();
    }

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void parcool$clickEverySharedMapping(InputConstants.Key key, CallbackInfo ci) {
        if (!PlatformServices.get().hasSingleKeyMappingTable()) return;
        for (KeyMapping mapping : ALL.values()) {
            if (mapping != null && ((IKeyMappingDuck) mapping).parcool$getKey().equals(key)) {
                ((IKeyMappingDuck) mapping).parcool$incrementClickCount();
            }
        }
        ci.cancel();
    }

    /**
     * Hands every shared key back to vanilla right after {@code KeyMapping.MAP} is rebuilt.
     *
     * <h2>Why the repair cannot wait for a tick</h2>
     * {@code resetMapping()} refills {@code MAP} from {@code ALL}, a {@code HashMap}, in its iteration
     * order - so the mapping that grabs a key is decided by the hash of its name, not by who owns the
     * action. On 1.21.1 the names ParCool uses ({@code key.parcool.Vault} and friends, all bound to the
     * right mouse button by default) sort after {@code key.use}: rebuilding the table alone therefore
     * hands right-click to a ParCool binding, and vanilla's {@code keyUse} stops receiving the click
     * and press events entirely - eating and block placing simply stop working.
     *
     * <p>That rebuild happens in exactly two places: {@code Options#load()} (every start) and
     * {@code KeyBindsList#resetMappingAndUpdateButtons()} - the latter is what runs when a player
     * changes <em>any</em> key in the Controls screen, which is precisely the reported case of binding
     * an action to the right mouse button and losing right-click for the whole session (the screen only
     * stops asking for the repair once a world has been loaded, because the old repair path ran from the
     * client tick).
     *
     * <p>Repairing here covers both call sites, leaves the vanilla code untouched, and is a no-op on
     * NeoForge, where {@code MAP} is a {@code KeyMappingLookup} that stores every mapping of a key.
     */
    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void parcool$restoreSharedVanillaKeys(CallbackInfo ci) {
        PlatformServices.get().restoreVanillaBindings();
    }
}
