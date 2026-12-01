package community.masterforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import community.masterforge.tool.ModularProjectile;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;

final class ModularProjectileRenderer extends ArrowRenderer<ModularProjectile, ModularProjectileRenderer.State> {
    static final class State extends ArrowRenderState {
        final ItemStackRenderState thrown = new ItemStackRenderState();
    }

    private final ItemModelResolver itemModels;

    ModularProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        itemModels = context.getItemModelResolver();
    }

    @Override protected Identifier getTextureLocation(State state) { return TippableArrowRenderer.NORMAL_ARROW_LOCATION; }
    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(ModularProjectile entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        itemModels.updateForNonLiving(state.thrown, entity.thrownItem(), ItemDisplayContext.GROUND, entity);
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if(state.thrown.isEmpty()) {
            super.submit(state, pose, collector, camera);
            return;
        }
        pose.pushPose();
        pose.rotate(camera.orientation);
        pose.rotateDegrees(Axis.ZP, state.ageInTicks * -42F);
        state.thrown.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
