package walknroll.zoodini;

import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;

public final class WebLauncher {
    public static void main(String[] args) {
        WebApplicationConfiguration config = new WebApplicationConfiguration();
        config.width = 1280;
        config.height = 720;
        config.storagePrefix = "zoodini_";
        config.useGL30 = false;
        config.preloadListener = loader -> loader.loadScript("freetype.js");
        new WebApplication(new GDXRoot() {
            @Override public void setScreen(com.badlogic.gdx.Screen screen) {
                super.setScreen(screen);
                if (screen != null) System.out.println("Scene " + screen.getClass().getSimpleName());
            }
        }, config);
    }
}
