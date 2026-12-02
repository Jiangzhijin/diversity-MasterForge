package community.masterforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import community.masterforge.MasterForge;
import community.masterforge.smeltery.Metal;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

final class MoltenGeometry {
    static final SpriteId STILL = sprite("molten_metal");
    static final SpriteId SLIME = sprite("slime_liquid");
    private static final SpriteId FLOW = sprite("molten_metal_flow");
    private static final SpriteId BLOOD = sprite("blazing_blood");
    private static final SpriteId BLOOD_FLOW = sprite("blazing_blood_flow");
    private static final SpriteId SLIME_FLOW = sprite("slime_liquid_flow");
    static final SpriteId LAVA = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.withDefaultNamespace("block/lava_still"));

    private static final SpriteId WATER = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.withDefaultNamespace("block/water_still"));
    private static final SpriteId WATER_FLOW = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.withDefaultNamespace("block/water_flow"));
    private static final SpriteId LAVA_FLOW = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.withDefaultNamespace("block/lava_flow"));

    private MoltenGeometry() {}

    static SpriteId still(Metal material) {
        return switch(material) {
            case WATER -> WATER;
            case LAVA -> LAVA;
            case BLAZING_BLOOD -> BLOOD;
            case BLUE_SLIME, PURPLE_SLIME -> SLIME;
            default -> STILL;
        };
    }

    static SpriteId flowing(Metal material) {
        return switch(material) {
            case WATER -> WATER_FLOW;
            case LAVA -> LAVA_FLOW;
            case BLAZING_BLOOD -> BLOOD_FLOW;
            case BLUE_SLIME, PURPLE_SLIME -> SLIME_FLOW;
            default -> FLOW;
        };
    }

    static int tint(Metal metal) {
        return metal == Metal.BLAZING_BLOOD ? 0xFFFFFFFF : metal.color;
    }

    record Appearance(net.minecraft.client.renderer.texture.TextureAtlasSprite still,
            net.minecraft.client.renderer.texture.TextureAtlasSprite flowing, int color, boolean translucent) {}

    static Appearance appearance(SpriteGetter sprites, net.neoforged.neoforge.fluids.FluidStack stack) {
        var fluid = stack.getFluid();
        var metal = community.masterforge.smeltery.MoltenFluids.metal(fluid);
        if(metal != null && metal != Metal.WATER && metal != Metal.LAVA && metal != Metal.MILK) return new Appearance(sprites.get(still(metal)), sprites.get(flowing(metal)), tint(metal), false);
        var model = net.minecraft.client.Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
        int tint = model.fluidTintSource() == null ? 0xFFFFFFFF : model.fluidTintSource().colorAsStack(stack);
        return new Appearance(model.stillMaterial().sprite(), model.flowingMaterial().sprite(), tint,
            model.layer() == net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT);
    }

    private static SpriteId sprite(String name) {
        return new SpriteId(TextureAtlas.LOCATION_BLOCKS, Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "block/" + name));
    }

    static void surface(PoseStack pose, SubmitNodeCollector nodes, SpriteGetter sprites, Metal metal,
            float x, float y, float z, float size) {
        surface(pose, nodes, sprites, still(metal), tint(metal), x, y, z, size);
    }

    static void lava(PoseStack pose, SubmitNodeCollector nodes, SpriteGetter sprites, float y) {
        surface(pose, nodes, sprites, LAVA, 0xFFFFFFFF, 0.13F, y, 0.13F, 0.74F);
    }

    static void tankLava(PoseStack pose, SubmitNodeCollector nodes, SpriteGetter sprites, float top) {
        var texture = sprites.get(LAVA);
        tankFuel(pose, nodes, new Appearance(texture, texture, 0xFFFFFFFF, false), top);
    }

    static void tankFuel(PoseStack pose, SubmitNodeCollector nodes, Appearance fuel, float top) {
        float min = 0.13F, max = 0.87F, bottom = 0.12F;
        rectangularSurface(pose, nodes, fuel, min, top, min, max - min, max - min);
        nodes.submitCustomGeometry(pose, materialType(fuel.translucent()), (part, vertices) -> {
            var out = fuel.still().wrap(vertices);
            int color = fuel.color();
            side(part, out, min, min, max, min, bottom, top, color, 0, -1);
            side(part, out, max, min, max, max, bottom, top, color, 1, 0);
            side(part, out, max, max, min, max, bottom, top, color, 0, 1);
            side(part, out, min, max, min, min, bottom, top, color, -1, 0);
        });
    }

    static void surface(PoseStack pose, SubmitNodeCollector nodes, SpriteGetter sprites, SpriteId sprite,
            int color, float x, float y, float z, float size) {
        rectangularSurface(pose, nodes, sprites, sprite, color, x, y, z, size, size);
    }

    static void rectangularSurface(PoseStack pose, SubmitNodeCollector nodes, SpriteGetter sprites, SpriteId sprite,
            int color, float x, float y, float z, float width, float depth) {
        rectangularSurface(pose, nodes, sprites.get(sprite), color, false, x, y, z, width, depth);
    }

    static void rectangularSurface(PoseStack pose, SubmitNodeCollector nodes, Appearance appearance,
            float x, float y, float z, float width, float depth) {
        rectangularSurface(pose, nodes, appearance.still(), appearance.color(), appearance.translucent(), x, y, z, width, depth);
    }

    private static void rectangularSurface(PoseStack pose, SubmitNodeCollector nodes,
            net.minecraft.client.renderer.texture.TextureAtlasSprite texture, int color,
            boolean translucent, float x, float y, float z, float width, float depth) {
        nodes.submitCustomGeometry(pose, materialType(translucent), (part, vertices) -> {
            var buffer = texture.wrap(vertices);
            top(part, buffer, x, y, z, width, depth, color);
        });
    }

    private static net.minecraft.client.renderer.rendertype.RenderType materialType(boolean translucent) {
        return translucent ? RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS) : RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS);
    }

    static void trough(PoseStack pose, SubmitNodeCollector nodes, SpriteGetter sprites, Metal metal,
            net.minecraft.core.Direction facing, float x, float z) {
        trough(pose, nodes, new Appearance(sprites.get(still(metal)), sprites.get(flowing(metal)), tint(metal), false), facing, x, z);
    }

    static void trough(PoseStack pose, SubmitNodeCollector nodes, Appearance appearance,
            net.minecraft.core.Direction facing, float x, float z) {
        var texture = appearance.flowing();
        float dx = facing.getStepX(), dz = facing.getStepZ();
        float backX = 0.5F - dx * 0.499F, backZ = 0.5F - dz * 0.499F;
        int color = appearance.color();
        nodes.submitCustomGeometry(pose, materialType(appearance.translucent()), (part, vertices) -> {
            var out = texture.wrap(vertices);
            float w = 0.075F, y = 1.413F;
            vertex(part, out, backX + dz*w, y, backZ - dx*w, 0, 0, color, 0, 1, 0);
            vertex(part, out, x + dz*w, y, z - dx*w, 0, 1, color, 0, 1, 0);
            vertex(part, out, x - dz*w, y, z + dx*w, 1, 1, color, 0, 1, 0);
            vertex(part, out, backX - dz*w, y, backZ + dx*w, 1, 0, color, 0, 1, 0);
        });
    }

    static void stream(PoseStack pose, SubmitNodeCollector nodes, SpriteGetter sprites, Metal metal,
            float x, float z, float bottom, float top) {
        stream(pose, nodes, new Appearance(sprites.get(still(metal)), sprites.get(flowing(metal)), tint(metal), false), x, z, bottom, top);
    }

    static void stream(PoseStack pose, SubmitNodeCollector nodes, Appearance appearance, float x, float z, float bottom, float top) {
        var texture = appearance.flowing();
        nodes.submitCustomGeometry(pose, materialType(appearance.translucent()), (part, vertices) -> {
            var buffer = texture.wrap(vertices);
            float r = 0.074F;
            int color = appearance.color();
            side(part, buffer, x-r, z-r, x+r, z-r, bottom, top, color, 0, -1);
            side(part, buffer, x+r, z-r, x+r, z+r, bottom, top, color, 1, 0);
            side(part, buffer, x+r, z+r, x-r, z+r, bottom, top, color, 0, 1);
            side(part, buffer, x-r, z+r, x-r, z-r, bottom, top, color, -1, 0);
        });
    }

    static void tankLayer(PoseStack pose, SubmitNodeCollector nodes, Appearance appearance,
            float x, float z, int width, int depth, float bottom, float height) {
        var texture = appearance.still();
        int color = appearance.color();
        // A single submission per liquid layer keeps large tanks from flooding the render queue.
        nodes.submitCustomGeometry(pose, materialType(appearance.translucent()), (part, vertices) -> {
            var out = texture.wrap(vertices);
            for(int dx = 0; dx < width; dx++) {
                for(int dz = 0; dz < depth; dz++) top(part, out, x + dx, height, z + dz, 1, 1, color);
            }
            for(float low = bottom; low < height; low += 1) {
                float high = Math.min(low + 1, height);
                for(int dx = 0; dx < width; dx++) {
                    side(part, out, x + dx, z + .001F, x + dx + 1, z + .001F, low, high, color, 0, -1);
                    side(part, out, x + dx + 1, z + depth - .001F, x + dx, z + depth - .001F, low, high, color, 0, 1);
                }
                for(int dz = 0; dz < depth; dz++) {
                    side(part, out, x + .001F, z + dz + 1, x + .001F, z + dz, low, high, color, -1, 0);
                    side(part, out, x + width - .001F, z + dz, x + width - .001F, z + dz + 1, low, high, color, 1, 0);
                }
            }
        });
    }

    private static void top(PoseStack.Pose part, VertexConsumer out, float x, float y, float z,
                            float width, float depth, int color) {
        vertex(part, out, x, y, z, 0, 0, color, 0, 1, 0);
        vertex(part, out, x, y, z + depth, 0, 1, color, 0, 1, 0);
        vertex(part, out, x + width, y, z + depth, 1, 1, color, 0, 1, 0);
        vertex(part, out, x + width, y, z, 1, 0, color, 0, 1, 0);
    }

    private static void side(PoseStack.Pose pose, VertexConsumer out, float x1, float z1, float x2, float z2,
            float bottom, float top, int color, float nx, float nz) {
        vertex(pose, out, x1, top, z1, 0, 0, color, nx, 0, nz);
        vertex(pose, out, x2, top, z2, 1, 0, color, nx, 0, nz);
        vertex(pose, out, x2, bottom, z2, 1, 1, color, nx, 0, nz);
        vertex(pose, out, x1, bottom, z1, 0, 1, color, nx, 0, nz);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z,
            float u, float v, int color, float nx, float ny, float nz) {
        out.addVertex(pose, x, y, z);
        out.setColor(color);
        out.setUv(u, v);
        out.setOverlay(OverlayTexture.NO_OVERLAY);
        out.setLight(15728880);
        out.setNormal(pose, nx, ny, nz);
    }
}
