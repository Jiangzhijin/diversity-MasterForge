package community.masterforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import community.masterforge.smeltery.TinkerTankEntity;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

final class TinkerTankRenderer implements BlockEntityRenderer<TinkerTankEntity, TinkerTankRenderer.State> {
    private final BlockEntityRendererProvider.Context context;

    static final class State extends BlockEntityRenderState {
        TinkerTankEntity.Volume volume;
        List<FluidStack> fluids = List.of();
    }

    TinkerTankRenderer(BlockEntityRendererProvider.Context context) { this.context = context; }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(TinkerTankEntity tank, State state, float tick, Vec3 camera, CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(tank, state, tick, camera, overlay);
        state.volume = tank.volume();
        state.fluids = state.volume == null ? List.of() : tank.visibleFluids();
    }

    @Override public AABB getRenderBoundingBox(TinkerTankEntity tank) {
        var volume = tank.volume();
        return volume == null ? new AABB(tank.getBlockPos()) : new AABB(
            volume.origin().getX(), volume.origin().getY(), volume.origin().getZ(),
            volume.origin().getX() + volume.width(), volume.origin().getY() + volume.height(), volume.origin().getZ() + volume.depth());
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        if(state.fluids.isEmpty()) return;
        var volume = state.volume;
        var origin = volume.origin().subtract(state.blockPos);
        int scale = Math.max(volume.capacity(), state.fluids.stream().mapToInt(FluidStack::getAmount).sum());
        float bottom = origin.getY() + .01F;
        float maxHeight = volume.height() - .02F;
        float x = origin.getX(), z = origin.getZ();
        int accumulated = 0;
        for(var stack : state.fluids) {
            accumulated += stack.getAmount();
            float top = origin.getY() + .01F + maxHeight * accumulated / scale;
            var appearance = MoltenGeometry.appearance(context.sprites(), stack);
            MoltenGeometry.tankLayer(pose, nodes, appearance, x, z,
                volume.width(), volume.depth(), bottom, top);
            bottom = top;
        }
    }
}
