plugins {
    java
    id("com.github.xpenatan.gdx-teavm") version "1.7.1"
}

repositories {
    mavenCentral()
    maven("https://teavm.org/maven/repository/")
}

sourceSets.main { java.srcDir("../core/src/main/java") }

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
    }
}
