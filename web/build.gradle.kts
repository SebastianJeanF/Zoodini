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
        // TeaVM's sort writes via indexed set(), which shifts entries in GDIAC's pooled list.
        .replace("PooledList<ZoodiniSprite>", "java.util.ArrayList<ZoodiniSprite>")
        // Decorative tree images overlap the map edges in level 17. Only the
        // bare ZoodiniSprite is scenery. Keep bounds checks for every actor.
        .replace("assert inBounds(sprite.getObstacle())",
            "assert sprite.getClass() == ZoodiniSprite.class || inBounds(sprite.getObstacle())")
        // A returning player would otherwise fall through from EXIT_STORYBOARD
        // to EXIT_PLAY and allocate the same level twice.
        .replace("\t\t\t\t\tstartGameplay(selectedLevel);",
            "\t\t\t\t\tstartGameplay(selectedLevel); break;")
        // Browsers cannot quit the application. Link back to the game repository instead.
        .replace("new TextButton(\"Quit\", skin)", "new TextButton(\"GitHub\", skin)")
        .replace("listener.exitScreen(MenuScene.this, GDXRoot.EXIT_QUIT);",
            "Gdx.net.openURI(\"https://github.com/SebastianJeanF/Zoodini\");")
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
        // The TMX loader resolves individual tile images relative to the map, even
        // when a TSX defines them. Embed the tree collection with map-relative paths.
        val trees = destinationDir.resolve("tilesets/trees.tsx").readText().substringAfter("<tileset ")
        val treeRef = Regex("""<tileset firstgid="(\d+)" source="([^"]*tilesets/)trees\.tsx"\s*/>""")
        destinationDir.resolve("maps").walkTopDown().filter { it.extension == "tmx" }.forEach { map ->
            val xml = map.readText()
            if (treeRef.containsMatchIn(xml)) {
                map.writeText(treeRef.replace(xml) { match ->
                    val (gid, folder) = match.destructured
                    "<tileset firstgid=\"$gid\" " + trees.replace("source=\"trees/", "source=\"" + folder + "trees/")
                })
            }
        }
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
