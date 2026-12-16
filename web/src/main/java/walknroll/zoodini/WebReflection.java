package walknroll.zoodini;

import org.teavm.extension.Autoregistered;
import org.teavm.extension.spi.reflection.SimpleReflectionPolicy;
import com.github.xpenatan.gdx.teavm.backends.shared.config.reflection.GdxReflectionHelper;

@Autoregistered
public class WebReflection extends SimpleReflectionPolicy {
    @Override
    protected void setup() {
        GdxReflectionHelper.applyDefaults(this::selectClasses);
        selectClasses(t -> t.name().startsWith("org.jbox2d.") ||
            t.name().startsWith("walknroll.zoodini.") ||
            t.name().startsWith("com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator") ||
            t.name().equals("com.badlogic.gdx.graphics.g2d.BitmapFont") ||
            t.name().equals("com.badlogic.gdx.graphics.Color") ||
            t.name().equals("com.badlogic.gdx.math.Vector2"))
            .foundByName().reflectableFields(field -> true)
            .reflectableMethods(m -> m.isConstructor() && withParameterCount(0).test(m));
    }
}
