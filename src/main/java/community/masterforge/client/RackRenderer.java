package community.masterforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import community.masterforge.gadget.RackEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

final class RackRenderer implements BlockEntityRenderer<RackEntity, RackRenderer.State> {
    static final class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        Direction facing;
    }

    private final BlockEntityRendererProvider.Context context;

    RackRenderer(BlockEntityRendererProvider.Context context) { this.context = context; }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(RackEntity rack, State state, float tick, Vec3 camera, CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(rack, state, tick, camera, overlay);
        state.facing = rack.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        context.itemModelResolver().updateForTopItem(state.item, rack.displayedItem(), ItemDisplayContext.FIXED,
            rack.getLevel(), null, (int)rack.getBlockPos().asLong());
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if(state.item.isEmpty()) return;
        pose.pushPose();
        pose.translate(.5F, .55F, .5F);
        pose.rotateDegrees(Axis.YP, 180F - state.facing.toYRot());
        pose.translate(0F, 0F, .12F);
        pose.scale(.55F, .55F, .55F);
        state.item.submit(pose, nodes, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
