package community.masterforge.compat;

import community.masterforge.MasterForge;
import community.masterforge.gadget.FancyFrame;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

final class FrameClientCheck {
    private static final BlockPos SUPPORT = new BlockPos(44, 150, 25);
    private static int stage;
    private static int ticks;
    private static int mappedAt;

    private FrameClientCheck() {}

    static void prepare(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var playerId = mc.player.getUUID();
        server.execute(() -> {
            var host = server.getPlayerList().getPlayer(playerId);
            var level = host.level();
            for(var pos : BlockPos.betweenClosed(SUPPORT.offset(-4, -2, -4), SUPPORT.offset(3, -2, 2))) {
                String pattern = pos.getX() % 2 == 0 ? "brownstone_road" : "brownstone_paver";
                level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, pattern)).defaultBlockState());
            }
            for(var pos : BlockPos.betweenClosed(SUPPORT.offset(-2, -1, 0), SUPPORT.offset(2, 1, 0))) {
                level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
            }
            var clear = MasterForge.frameItem(FancyFrame.Style.CLEAR);
            clear.useOn(new UseOnContext(level, host, InteractionHand.MAIN_HAND, clear.getDefaultInstance(), hit(SUPPORT.west())));
            var golden = MasterForge.frameItem(FancyFrame.Style.GOLD);
            golden.useOn(new UseOnContext(level, host, InteractionHand.MAIN_HAND, golden.getDefaultInstance(), hit(SUPPORT.east())));
            level.getEntitiesOfClass(FancyFrame.class, new AABB(SUPPORT.east().north()), frame -> frame.style() == FancyFrame.Style.GOLD)
                .getFirst().setItem(Items.DIAMOND.getDefaultInstance());
            host.getInventory().setItem(0, MasterForge.frameItem(FancyFrame.Style.COBALT).getDefaultInstance());
            var map = MapItem.create(level, 40, 20, (byte)0, true, false);
            var colors = MapItem.getSavedData(map, level);
            for(int y = 0; y < 128; y++) {
                for(int x = 0; x < 128; x++) {
                    MapColor color = Math.abs(x - 64 + (y - 64) / 4) <= 14 ? MapColor.COLOR_LIGHT_BLUE
                        : (x + y) % 31 < 9 ? MapColor.GRASS : MapColor.SAND;
                    colors.setColor(x, y, color.getPackedId(MapColor.Brightness.NORMAL));
                }
            }
            host.getInventory().setItem(1, map);
            host.teleportTo(level, 44.5, 149, 21.8, Set.of(), 0F, 1F, false);
        });
    }

    static void tick(Minecraft mc) {
        if(stage == 4) return;
        var player = mc.player;
        if(++ticks > 180) throw new AssertionError("fancy frame client check timed out at stage " + stage);
        if(stage == 0) {
            var expected = MasterForge.frameItem(FancyFrame.Style.COBALT);
            player.getInventory().setSelectedSlot(0);
            if(!player.getMainHandItem().is(expected) || player.getX() < 44 || !mc.level.getBlockState(SUPPORT).is(Blocks.SMOOTH_STONE)) return;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit(SUPPORT));
            stage = 1;
        }
        var frame = mc.level.getEntitiesOfClass(FancyFrame.class, new AABB(SUPPORT.north()),
            entry -> entry.style() == FancyFrame.Style.COBALT).stream().findFirst().orElse(null);
        if(frame == null) return;
        if(stage == 1) {
            player.getInventory().setSelectedSlot(1);
            if(!player.getMainHandItem().is(Items.FILLED_MAP)) return;
            mc.gameMode.interact(player, frame, new EntityHitResult(frame), InteractionHand.MAIN_HAND);
            stage = 2;
        } else if(stage == 2 && frame.getItem().is(Items.FILLED_MAP)) {
            if(mappedAt == 0) mappedAt = ticks;
            if(ticks - mappedAt < 20) return;
            checkFrameModel(mc, frame);
            Screenshot.grab(mc.gameDirectory, "display-frames-027.png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> System.out.println("FRAME_SCREENSHOT: " + message.getString()));
            mc.gameMode.interact(player, frame, new EntityHitResult(frame), InteractionHand.MAIN_HAND);
            stage = 3;
        } else if(stage == 3 && frame.getRotation() == 1) {
            System.out.println("FANCY_FRAME_CLIENT_CHECK_PASSED: true wall place, rendered synchronized variant and map, client rotation packet");
            stage = 4;
            ForgeClientCheck.preparePiggyback(mc);
        }
    }

    @SuppressWarnings("unchecked")
    private static void checkFrameModel(Minecraft mc, FancyFrame frame) {
        var renderer = (ItemFrameRenderer<FancyFrame>)mc.getEntityRenderDispatcher().getRenderer(frame);
        var render = renderer.createRenderState();
        renderer.extractRenderState(frame, render, 0F);
        if(render.mapId == null || render.frameModel.isEmpty()) throw new AssertionError("map or style model did not reach the renderer");
    }

    private static BlockHitResult hit(BlockPos support) {
        return new BlockHitResult(Vec3.atCenterOf(support).relative(Direction.NORTH, .5), Direction.NORTH, support, false);
    }
}
