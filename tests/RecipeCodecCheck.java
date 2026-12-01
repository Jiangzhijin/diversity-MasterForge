import community.masterforge.tool.AssemblyRecipe;
import community.masterforge.tool.RepairRecipe;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.JsonOps;
import com.google.gson.JsonObject;
import net.minecraft.network.codec.StreamCodec;

public class RecipeCodecCheck {
    public static void main(String[] args) {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        // Prove that the previous codec rejects a separately loaded recipe.
        var old = StreamCodec.unit(new AssemblyRecipe());
        boolean rejected = false;
        try { old.encode(null, new AssemblyRecipe()); }
        catch (IllegalStateException expected) { rejected = true; }
        if (!rejected) throw new AssertionError("old failure not reproduced");

        for (int reload = 0; reload < 10; reload++) {
            var assembly = MapCodec.unit(AssemblyRecipe::new).codec().parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow();
            AssemblyRecipe.STREAM_CODEC.encode(null, assembly);
            var received = AssemblyRecipe.STREAM_CODEC.decode(null);
            AssemblyRecipe.STREAM_CODEC.encode(null, received);
            var repair = MapCodec.unit(RepairRecipe::new).codec().parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow();
            RepairRecipe.STREAM_CODEC.encode(null, repair);
            RepairRecipe.STREAM_CODEC.encode(null, RepairRecipe.STREAM_CODEC.decode(null));
        }
        System.out.println("Old failure reproduced; assembly and repair codec reload checks passed");
    }
}
