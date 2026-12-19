package com.rejamus.kitpreview.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives the overlay access to the position and size of the container GUI. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
	@Accessor("leftPos")
	int rejamus$getLeftPos();

	@Accessor("topPos")
	int rejamus$getTopPos();

	@Accessor("imageWidth")
	int rejamus$getImageWidth();

	@Accessor("imageHeight")
	int rejamus$getImageHeight();
}
