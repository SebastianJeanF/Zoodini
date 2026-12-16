# Zoodini for the browser

The web target builds the Java game from `core/src/main/java` with libGDX and TeaVM. It uses a separate Gradle project so the existing desktop builds keep their own dependencies.

## Run locally

Use JDK 21 and Gradle 9.9.3. From the repository root, run

```sh
gradle -p web -Dorg.gradle.jvmargs=-Xmx5g browserGame
python3 -m http.server 8080 --directory web/build/dist/js/webapp
```

Open [localhost:8080](http://localhost:8080/) in a desktop browser. The game uses WebGL, a keyboard and a mouse. Saves and settings stay in the browser.

## Publish

GitHub Actions builds the game on changes to the web target, core Java code, assets or bundled libraries on the `web` branch. It checks the title screen, character movement and all 19 levels in Chromium before publishing the static site to GitHub Pages. To refresh the game after a desktop update, merge `main` into `web` and push `web`.

The web build uses JBox2D for physics and preloads the game's assets. It packs the seven story panels into a WebGL-friendly grid and uses a browser asset loader for the original manifests. The desktop source and art stay unchanged.
