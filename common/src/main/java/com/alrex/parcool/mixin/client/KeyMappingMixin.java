package com.alrex.parcool.mixin.client;

import com.alrex.parcool.client.input.KeyBindings;
import com.alrex.parcool.compat.IKeyMappingDuck;
import com.alrex.parcool.platform.PlatformServices;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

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

    @Unique
    private static boolean parcool$shouldDispatch(KeyMapping mapping, InputConstants.Key key, boolean down) {
        if (!down) {
            return true;
        }
        String name = mapping.getName();
        boolean ctrl = KeyBindings.isControlModifierDown();
        boolean alt = KeyBindings.isAltModifierDown();
        if ("key.parcool.Enable".equals(name)) {
            return ctrl;
        }
        if ("key.parcool.openSetting".equals(name)) {
            return alt;
        }
        // When Ctrl+Enable or Alt+OpenSettings is pressed, avoid triggering unmodified bindings sharing that key (e.g. key.socials).
        if (!name.startsWith("key.parcool.")) {
            if (ctrl && KeyBindings.keyOf(KeyBindings.getKeyBindEnable()).equals(key)) {
                return false;
            }
            if (alt && KeyBindings.keyOf(KeyBindings.getKeyActivateParCool()).equals(key)) {
                return false;
            }
        }
        return true;
    }

    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void parcool$setEverySharedMapping(InputConstants.Key key, boolean down, CallbackInfo ci) {
        if (!PlatformServices.get().hasSingleKeyMappingTable()) return;
        for (KeyMapping mapping : ALL.values()) {
            if (mapping != null && ((IKeyMappingDuck) mapping).parcool$getKey().equals(key)) {
                if (parcool$shouldDispatch(mapping, key, down)) {
                    mapping.setDown(down);
                }
            }
        }
        ci.cancel();
    }

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void parcool$clickEverySharedMapping(InputConstants.Key key, CallbackInfo ci) {
        if (!PlatformServices.get().hasSingleKeyMappingTable()) return;
        for (KeyMapping mapping : ALL.values()) {
            if (mapping != null && ((IKeyMappingDuck) mapping).parcool$getKey().equals(key)) {
                if (parcool$shouldDispatch(mapping, key, true)) {
                    ((IKeyMappingDuck) mapping).parcool$incrementClickCount();
                }
            }
        }
        ci.cancel();
    }

    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void parcool$restoreSharedVanillaKeys(CallbackInfo ci) {
        PlatformServices.get().restoreVanillaBindings();
    }
}
