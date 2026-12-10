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
        registration.registerBlockDataProvider(Contents.INSTANCE, SmelteryEntity.class);
        registration.registerBlockDataProvider(Contents.INSTANCE, CastingEntity.class);
    }

    @Override public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Contents.INSTANCE, FoundryBlock.class);
    }

    private enum Contents implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override public Identifier getUid() {
            return Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "foundry_contents");
        }

        @Override public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if(accessor.getBlockEntity() instanceof SmelteryEntity furnace) {
                data.putInt("capacity", furnace.capacityMb());
                for(Metal metal : Metal.values()) {
                    int amount = furnace.amountMb(metal);
                    if(amount > 0) data.putInt(metal.id(), amount);
                }
            } else if(accessor.getBlockEntity() instanceof CastingEntity casting) {
                var fluid = casting.visibleRecipeFluid();
                if(!fluid.isEmpty()) {
                    data.putString("casting_fluid", BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString());
                    data.putInt("casting_amount", fluid.getAmount());
                } else if(casting.liquid() != null) {
                    data.putInt(casting.liquid().id(), casting.visibleCastingAmount());
                }
                data.putInt("cooling", casting.cooling());
            }
        }

        @Override public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            int used = 0;
            for(Metal metal : Metal.values()) {
                int amount = data.getIntOr(metal.id(), 0);
                if(amount <= 0) continue;
                used += amount;
                tooltip.add(fluidLine(MoltenFluids.source(metal).getFluidType().getDescription(), amount));
            }
            int capacity = data.getIntOr("capacity", 0);
            if(capacity > 0) tooltip.add(Component.translatable("gui.masterforge.smeltery.capacity_details",
                capacity, used, Math.max(0, capacity - used)));
            Identifier id = Identifier.tryParse(data.getStringOr("casting_fluid", ""));
            int amount = data.getIntOr("casting_amount", 0);
            if(id != null && amount > 0) {
                var fluid = BuiltInRegistries.FLUID.getValue(id);
                tooltip.add(fluidLine(fluid.getFluidType().getDescription(), amount));
            }
            int cooling = data.getIntOr("cooling", 0);
            if(cooling > 0) tooltip.add(Component.translatable("jade.masterforge.casting_cooling", cooling));
        }

        private static Component fluidLine(Component name, int amount) {
            return Component.translatable("gui.masterforge.smeltery.liquid_hint", name, amount);
        }
    }
}
