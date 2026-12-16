import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

plugins {
    java
    id("com.github.xpenatan.gdx-teavm") version "1.7.1"
}

repositories {
    mavenCentral()
    maven("https://teavm.org/maven/repository/")
}

// Keep desktop code and dependencies intact. Adapt only the web build's copy.
val webCore by tasks.registering(Sync::class) {
    from("../core/src/main/java")
    into(layout.buildDirectory.dir("webCore"))
    filter { line: String -> line
        .replace("edu.cornell.gdiac.assets.AssetDirectory", "walknroll.zoodini.web.AssetDirectory")
        .replace("sprites.sort(ZoodiniSprite.Comparison);", "sprites.sort(ZoodiniSprite.Comparison); if (webFrames++ < 2) System.out.println(\"sprites \"+sprites.size()+\" avatar \"+getAvatar().getPosition());")
        .replace("public void draw(SpriteBatch batch, Camera camera) {", "private int webFrames; public void draw(SpriteBatch batch, Camera camera) {")
        .replace("obj.draw(batch);", "if(webFrames < 3) System.out.println(\"drawing \" + obj.getClass().getSimpleName()); obj.draw(batch);")
        .replace("mapRenderer.renderTileLayer((TiledMapTileLayer) groundLayer);", "mapRenderer.renderTileLayer((TiledMapTileLayer) groundLayer); batch.flush();")
        .replace("for (ZoodiniSprite obj : sprites) {", "batch.flush(); for (ZoodiniSprite obj : sprites) {")
        .replace("batch.drawMesh(this.mesh, this.transform, false);", "batch.flush(); batch.drawMesh(this.mesh, this.transform, false); batch.flush();")
        .replace("Controllers.get().getXBoxControllers()", "new Array<XBoxController>()")
    }
}
sourceSets.main { java.srcDir(webCore) }

dependencies {
    implementation(files("../dependencies/gdiac.jar"))
    implementation("com.badlogicgames.gdx:gdx:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-ai:1.8.2")
    implementation("com.badlogicgames.gdx:gdx-box2d-gwt:1.14.2") { isTransitive = false }
    implementation("com.badlogicgames.gdx:gdx-freetype:1.14.2")
    implementation("com.badlogicgames.gdx-controllers:gdx-controllers-core:2.2.4")
    implementation("com.github.xpenatan.gdx-teavm:gdx-freetype-web:1.7.1")
    implementation("com.github.xpenatan.gdx-teavm:gdx-controllers-web:1.7.1")
    implementation("org.apache.commons:commons-text:1.13.0")
}

// Pack the seven story panels in a grid that fits a 4096px WebGL texture.
val webAssets by tasks.registering(Sync::class) {
    from("../assets")
    exclude("textures/ui/storyboard/panel?.png")
    into(layout.buildDirectory.dir("webAssets"))
    doLast {
        val sheet = destinationDir.resolve("textures/ui/storyboard/panelsheet.png")
        val src = ImageIO.read(sheet)
        val dst = BufferedImage(3840, 2160, BufferedImage.TYPE_INT_RGB)
        val g = dst.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        for (i in 0..6) {
            val x = (i % 3) * 1280
            val y = (i / 3) * 720
            g.drawImage(src, x, y, x + 1280, y + 720, i * src.width / 7, 0,
                (i + 1) * src.width / 7, src.height, null)
        }
        g.dispose()
        ImageIO.write(dst, "png", sheet)
        val manifest = destinationDir.resolve("jsons/assets.json")
        val data = manifest.readText()
        val start = data.indexOf("\"storyboard\"")
        manifest.writeText(data.take(start) + data.drop(start)
            .replaceFirst("\"rows\": 1", "\"rows\": 3")
            .replaceFirst("\"cols\": 7", "\"cols\": 3"))
    }
}
// The TeaVM generator copies assets and builds its manifest before packaging.
tasks.matching { it.name == "generateJavaScript" }.configureEach { dependsOn(webAssets) }

gdxTeaVM {
    assets(file("build/webAssets"))
    js {
        mainClass = "walknroll.zoodini.WebLauncher"
        htmlTitle = "Zoodini"
        htmlWidth = 1280
        htmlHeight = 720
        obfuscated = false
        preservedClasses.add("com.badlogic.gdx.graphics.g2d.BitmapFont")
        preservedClasses.addAll(file("../assets/uiskins/zoodini/uiskin.json").readLines()
            .filter { it.startsWith("com.badlogic.gdx.") }.map { it.substringBefore(":") })
    }
}

tasks.register<Copy>("browserGame") {
    dependsOn("gdx_teavm_web_js_build")
    from("index.html")
    into(layout.buildDirectory.dir("dist/js/webapp"))
}
