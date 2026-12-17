/*
 * Copyright (c) 2026 GeyserMC. https://geysermc.org
 *
 * This file is part of Rainbow.
 *
 * Rainbow is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, either
 * version 3 of the License, or (at your option) any later version.
 *
 * Rainbow is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR
 * PURPOSE. See the GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License along with
 * Rainbow. If not, see <https://www.gnu.org/licenses/>.
 */

package org.geysermc.rainbow.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.OversizedItemRenderer;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.OversizedItemRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStackTemplate;
import org.geysermc.rainbow.RainbowIO;
import org.geysermc.rainbow.client.mixin.PictureInPictureRendererAccessor;
import org.geysermc.rainbow.image.NativeImageUtil;
import org.geysermc.rainbow.mapping.AssetResolver;
import org.geysermc.rainbow.mapping.PackSerializer;
import org.geysermc.rainbow.mapping.PackSerializingContext;
import org.geysermc.rainbow.mapping.texture.TextureHolder;
import org.geysermc.rainbow.mapping.texture.TextureResource;
import org.joml.Matrix3x2f;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class RenderedTextureHolder extends TextureHolder {
    private final ItemStackTemplate stackToRender;

    public RenderedTextureHolder(Identifier identifier, ItemStackTemplate stackToRender) {
        super(identifier);
        this.stackToRender = stackToRender;
    }

    @Override
    public Optional<TextureResource> load(AssetResolver assetResolver, ProblemReporter reporter) {
        throw new UnsupportedOperationException("Rendered texture does not support loading");
    }

    @Override
    public CompletableFuture<?> save(PackSerializingContext context) {
        TrackingItemStackRenderState itemRenderState = new TrackingItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(itemRenderState, stackToRender.create(), ItemDisplayContext.GUI, null, null, 0);
        itemRenderState.setOversizedInGui(true);

        GuiItemRenderState guiItemRenderState = new GuiItemRenderState(new Matrix3x2f(), itemRenderState, 0, 0, null);
        ScreenRectangle sizeBounds = guiItemRenderState.oversizedItemBounds();
        Objects.requireNonNull(sizeBounds);
        OversizedItemRenderState oversizedRenderState = new OversizedItemRenderState(guiItemRenderState, sizeBounds.left(), sizeBounds.top(), sizeBounds.right() + 4, sizeBounds.bottom() + 4);

        try (OversizedItemRenderer itemRenderer = new OversizedItemRenderer()) {
            //noinspection DataFlowIssue
            ((PictureInPictureCopyRenderer) itemRenderer).rainbow$allowTextureCopy();
            itemRenderer.prepare(oversizedRenderState, new GuiRenderState(), Minecraft.getInstance().gameRenderer.featureRenderDispatcher(), 4);
            return writeAsPNG(context.serializer(), context.paths().texturePath(this), ((PictureInPictureRendererAccessor) itemRenderer).getTexture());
        }
    }

    // Simplified TextureUtil#writeAsPNG with some modifications to flip the image and just generate it at full size
    private static CompletableFuture<?> writeAsPNG(PackSerializer serializer, Path path, GpuTexture texture) {
        RenderSystem.assertOnRenderThread();

        int width = texture.getWidth(0);
        int height = texture.getHeight(0);
        int bufferSize = texture.getFormat().blockSize() * width * height;

        GpuBuffer buffer = RenderSystem.getDevice().createBuffer(() -> "Texture output buffer", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ, bufferSize);
        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();

        CompletableFuture<?> future = new CompletableFuture<>();
        Runnable writer = () -> {
            try (GpuBufferSlice.MappedView mappedView = buffer.map(true, false)) {
                RainbowIO.safeIO(() -> {
                    try (NativeImage image = new NativeImage(width, height, false)) {
                        for (int y = 0; y < height; y++) {
                            for (int x = 0; x < width; x++) {
                                int colour = mappedView.data().getInt((x + y * width) * texture.getFormat().blockSize());
                                image.setPixelABGR(x, height - y - 1, colour);
                            }
                        }

                        serializer.saveTexture(NativeImageUtil.writeToByteArray(image), path).join();
                    }
                });
            } finally {
                buffer.close();
                future.complete(null);
            }
        };
        commandEncoder.copyTextureToBuffer(texture, buffer, 0L, 0);
        RenderSystem.queueFencedTask(writer);
        return future;
    }
}
