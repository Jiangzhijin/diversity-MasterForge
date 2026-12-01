package community.masterforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import community.masterforge.MasterForge;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AbstractCubeMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.monster.cubemob.Slime;

final class BlueSlimeRenderer extends AbstractCubeMobRenderer<Slime, SlimeRenderState, SlimeModel> {
    private static final Identifier SURFACE = Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "textures/entity/blue_slime.png");

    BlueSlimeRenderer(EntityRendererProvider.Context context) {
        super(context, new SlimeModel(context.bakeLayer(ModelLayers.SLIME)));
        var shell = new SlimeModel(context.bakeLayer(ModelLayers.SLIME_OUTER));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, SlimeRenderState state, float yaw, float pitch) {
                if(state.isInvisible && !state.appearsGlowing()) return;
                var pipeline = state.isInvisible ? RenderTypes.outline(SURFACE) : RenderTypes.entityTranslucent(SURFACE);
                nodes.order(1).submitModel(shell, state, pose, pipeline, light, getOverlayCoords(state, 0F), state.outlineColor);
            }
        });
    }

    @Override public Identifier getTextureLocation(SlimeRenderState state) { return SURFACE; }
    @Override public SlimeRenderState createRenderState() { return new SlimeRenderState(); }
}
