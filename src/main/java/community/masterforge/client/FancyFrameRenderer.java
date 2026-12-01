package community.masterforge.client;

import community.masterforge.MasterForge;
import community.masterforge.gadget.FancyFrame;
import community.masterforge.gadget.FancyFrameSurface;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;

final class FancyFrameRenderer extends ItemFrameRenderer<FancyFrame> {
    private final BlockModelResolver models;

    FancyFrameRenderer(EntityRendererProvider.Context context) {
        super(context);
        models = context.getBlockModelResolver();
    }

    @Override public void extractRenderState(FancyFrame frame, ItemFrameRenderState state, float partialTick) {
        super.extractRenderState(frame, state, partialTick);
        if(!state.isInvisible) {
            var surface = MasterForge.FANCY_FRAME_SURFACE.get().defaultBlockState()
                .setValue(FancyFrameSurface.STYLE, frame.style()).setValue(FancyFrameSurface.MAP, state.mapId != null);
            models.update(state.frameModel, surface, BLOCK_DISPLAY_CONTEXT);
        }
    }
}
