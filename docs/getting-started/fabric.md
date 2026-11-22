# Fabric

Add the Dryaides Maven to `build.gradle`:

```groovy
repositories {
    exclusiveContent {
        forRepository {
            maven {
                name = "Dryaides"
                url = "https://maven.dryaides.com/releases"
            }
        }
        filter { includeGroup "dev.dryaides" }
    }
}
```

Depend on the build for your game version:

```groovy
dependencies {
    // 1.21.1 and older (Loom remaps the jar)
    modImplementation "dev.dryaides:minuit-fabric-1.21.1:2.0.0"
    // 26.x
    implementation "dev.dryaides:minuit-fabric-26.1.2:2.0.0"
}
```

Declare it in `fabric.mod.json` so the launcher asks the player for minuit:

```json
"depends": { "minuit": ">=2.0.0 <3.0.0" }
```

Register your theme in your client entry point, then open a screen:

```java
public class MyModClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        Themes.register(Themes.defaultTheme().as("mymod"));
    }
}
```

On Fabric a keybind field binds the key alone, without Ctrl, Shift or Alt (see [keybind field](../guides/keybind-field.md)).
Next: [a simple screen](../guides/simple-screen.md).
