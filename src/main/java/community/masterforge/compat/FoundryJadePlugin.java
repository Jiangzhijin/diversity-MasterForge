package community.masterforge.compat;

import community.masterforge.MasterForge;
import community.masterforge.smeltery.CastingEntity;
import community.masterforge.smeltery.FoundryBlock;
import community.masterforge.smeltery.Metal;
import community.masterforge.smeltery.MoltenFluids;
import community.masterforge.smeltery.SmelteryEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class FoundryJadePlugin implements IWailaPlugin {
    @Override public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(ServerContents.INSTANCE, SmelteryEntity.class);
        registration.registerBlockDataProvider(ServerContents.INSTANCE, CastingEntity.class);
    }

    @Override public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(ClientContents.INSTANCE, FoundryBlock.class);
    }

    private static final Identifier UID = Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "foundry_contents");

    private static boolean collectContents(CompoundTag data, BlockEntity entity) {
        if(entity instanceof SmelteryEntity furnace) {
            data.putInt("capacity", furnace.capacityMb());
            for(Metal metal : Metal.values()) {
                int amount = furnace.amountMb(metal);
                if(amount > 0) data.putInt(metal.id(), amount);
            }
        } else if(entity instanceof CastingEntity casting) {
            var fluid = casting.visibleRecipeFluid();
            if(!fluid.isEmpty()) {
                data.putString("casting_fluid", BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString());
                data.putInt("casting_amount", fluid.getAmount());
            } else if(casting.liquid() != null) {
                data.putInt(casting.liquid().id(), casting.visibleCastingAmount());
            }
            data.putInt("cooling", casting.cooling());
            data.putBoolean("casting", true);
            if(casting.hasCooledResult()) {
                var result = casting.displayedItem();
                data.putString("casting_result", BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
                data.putInt("casting_result_count", result.getCount());
            }
        } else {
            return false;
        }
        return true;
    }

    private enum ServerContents implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override public Identifier getUid() {
            return UID;
        }

        @Override public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            var contents = new CompoundTag();
            if (collectContents(contents, accessor.getBlockEntity())) data.put("masterforge_foundry", contents);
        }

    }

    private enum ClientContents implements IBlockComponentProvider {
        INSTANCE;

        @Override public Identifier getUid() {
            return UID;
        }

        @Override public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            var serverContents = accessor.getServerData().getCompound("masterforge_foundry");
            CompoundTag data = serverContents.orElseGet(CompoundTag::new);
            // 方块实体已通过 Minecraft 同步，只有客户端安装 Jade 时也能显示。
            if(serverContents.isEmpty() && !collectContents(data, accessor.getBlockEntity())) return;
            int used = 0;
            for(Metal metal : Metal.values()) {
                int amount = data.getIntOr(metal.id(), 0);
                if(amount <= 0) continue;
                used += amount;
                tooltip.add(fluidLine(MoltenFluids.source(metal).getFluidType().getDescription(), amount));
            }
            int capacity = data.getIntOr("capacity", 0);
            if(capacity > 0) tooltip.add(Component.translatable("jade.masterforge.smeltery_capacity",
                capacity, used, Math.max(0, capacity - used)));
            Identifier id = Identifier.tryParse(data.getStringOr("casting_fluid", ""));
            int amount = data.getIntOr("casting_amount", 0);
            if(id != null && amount > 0) {
                var fluid = BuiltInRegistries.FLUID.getValue(id);
                tooltip.add(fluidLine(fluid.getFluidType().getDescription(), amount));
            }
            int cooling = data.getIntOr("cooling", 0);
            if(cooling > 0) tooltip.add(Component.translatable("jade.masterforge.casting_cooling", cooling));
            int resultCount = data.getIntOr("casting_result_count", 0);
            if(resultCount > 0) {
                var resultId = Identifier.tryParse(data.getStringOr("casting_result", ""));
                if(resultId != null) {
                    var result = BuiltInRegistries.ITEM.getValue(resultId).getDefaultInstance();
                    tooltip.add(Component.translatable("jade.masterforge.casting_result", result.getHoverName(), resultCount));
                }
            } else if(data.getBooleanOr("casting", false) && used == 0 && amount == 0 && cooling == 0) {
                tooltip.add(Component.translatable("jade.masterforge.casting_empty"));
            }
        }

        private static Component fluidLine(Component name, int amount) {
            return Component.translatable("gui.masterforge.smeltery.liquid_hint", name, amount);
        }
    }
}
