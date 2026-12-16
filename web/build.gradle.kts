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

gdxTeaVM {
    assets(file("../assets"))
    js {
        mainClass = "walknroll.zoodini.WebLauncher"
        htmlTitle = "Zoodini"
        htmlWidth = 1280
        htmlHeight = 720
        obfuscated = false
        preservedClasses.addAll(file("../assets/uiskins/zoodini/uiskin.json").readLines()
            .filter { it.startsWith("com.badlogic.gdx.") }.map { it.substringBefore(":") })
    }
}
