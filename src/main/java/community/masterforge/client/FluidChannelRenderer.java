package community.masterforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import community.masterforge.smeltery.FluidChannelEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

final class FluidChannelRenderer implements BlockEntityRenderer<FluidChannelEntity, FluidChannelRenderer.State> {
    private final BlockEntityRendererProvider.Context context;

    static final class State extends BlockEntityRenderState {
        FluidStack fluid = FluidStack.EMPTY;
        Direction.Axis axis;
    }

    FluidChannelRenderer(BlockEntityRendererProvider.Context context) { this.context = context; }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(FluidChannelEntity channel, State state, float tick, Vec3 camera, CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(channel, state, tick, camera, overlay);
        state.fluid = channel.visibleFluid();
        state.axis = channel.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis();
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if(state.fluid.isEmpty()) return;
        var appearance = MoltenGeometry.appearance(context.sprites(), state.fluid);
        float height = .134F + .23F * state.fluid.getAmount() / FluidType.BUCKET_VOLUME;
        boolean northSouth = state.axis == Direction.Axis.Z;
        MoltenGeometry.rectangularSurface(pose, nodes, appearance,
            northSouth ? .126F : .001F, height, northSouth ? .001F : .126F,
            northSouth ? .748F : .998F, northSouth ? .998F : .748F);
    }
}
