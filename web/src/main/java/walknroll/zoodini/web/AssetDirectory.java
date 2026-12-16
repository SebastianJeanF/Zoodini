package walknroll.zoodini.web;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.TimeUtils;
import edu.cornell.gdiac.graphics.SpriteSheet;

/**
 * Loads Zoodini's two manifests from the browser's preloaded files. GDIAC's
 * desktop loader uses synthetic file names for inline JSON, sprite sheets,
 * regions and scaled fonts. TeaVM would try to download those names as URLs.
 * Audio and UI skins are loaded directly by SoundController and the scenes.
 */
public final class AssetDirectory implements Disposable {
    private final String manifest;
    private final ObjectMap<String, Object> items = new ObjectMap<>();
    private final Array<Runnable> pending = new Array<>();
    private int completed;

    public AssetDirectory(String manifest) {
        this.manifest = manifest;
    }

    public void loadAssets() {
        if (pending.size != 0) return;
        JsonValue root = new JsonReader().parse(Gdx.files.internal(manifest));
        for (JsonValue entry : root.get("jsons")) {
            pending.add(() -> items.put(entry.name, entry.isString()
                ? new JsonReader().parse(Gdx.files.internal(entry.asString())) : entry));
        }
        for (JsonValue entry : root.get("textures")) {
            pending.add(() -> loadTexture(entry));
        }
        if (root.has("fonts")) {
            for (JsonValue entry : root.get("fonts")) {
                pending.add(() -> loadFont(entry));
            }
        }
    }

    private void loadTexture(JsonValue entry) {
        String path = entry.isString() ? entry.asString() : entry.getString("file");
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        items.put(entry.name, texture);
        if (entry.has("sprites")) {
            for (JsonValue sheet : entry.get("sprites")) {
                items.put(entry.name + "." + sheet.name, new SpriteSheet(texture,
                    sheet.getInt("rows"), sheet.getInt("cols"), sheet.getInt("size")));
            }
        }
        if (entry.has("atlas")) {
            for (JsonValue region : entry.get("atlas")) {
                // The boot atlas stores corners rather than dimensions.
                int[] bounds = region.asIntArray();
                items.put(entry.name + "." + region.name, new TextureRegion(texture,
                    bounds[0], bounds[1], bounds[2] - bounds[0], bounds[3] - bounds[1]));
            }
        }
    }

    private void loadFont(JsonValue entry) {
        FreeTypeFontGenerator font = new FreeTypeFontGenerator(Gdx.files.internal(entry.getString("file")));
        try {
            FreeTypeFontGenerator.FreeTypeFontParameter options = new FreeTypeFontGenerator.FreeTypeFontParameter();
            options.size = entry.getInt("size");
            items.put(entry.name, font.generateFont(options));
        } finally {
            font.dispose();
        }
    }

    public boolean update(int budgetMillis) {
        long start = TimeUtils.millis();
        while (completed < pending.size) {
            pending.get(completed).run();
            completed++;
            if (TimeUtils.millis() - start >= budgetMillis) break;
        }
        return completed == pending.size;
    }

    public float getProgress() {
        return pending.size == 0 ? 0f : (float) completed / pending.size;
    }

    public void finishLoading() {
        loadAssets();
        while (completed < pending.size) {
            pending.get(completed).run();
            completed++;
        }
    }

    @SuppressWarnings("unchecked")
    public <T> T getEntry(String name, Class<T> type) {
        if (!items.containsKey(name) && completed < pending.size) finishLoading();
        Object value = items.get(name);
        if (value == null) throw new GdxRuntimeException("Missing " + name + " in " + manifest);
        return (T) value;
    }

    public void unloadAssets() {
        for (Object value : items.values()) {
            if (value instanceof Disposable asset) asset.dispose();
        }
        items.clear();
        pending.clear();
        completed = 0;
    }

    @Override
    public void dispose() {
        unloadAssets();
    }
}
