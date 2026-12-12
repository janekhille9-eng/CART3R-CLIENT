package cart3r.client.mixin;

import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.gl.ShaderProgramKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(ShaderProgramKeys.class)
public interface ShaderProgramKeysAccessor {
    @Accessor("ALL")
    static List<ShaderProgramKey> cart3r$getAll() {
        throw new AssertionError("Mixin accessor was not transformed");
    }
}
