# Forge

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

```groovy
dependencies {
    // ForgeGradle
    implementation fg.deobf("dev.dryaides:minuit-forge-1.20.1:2.2.0")
}
```

Declare it in `mods.toml`:

```toml
[[dependencies.mymod]]
modId = "minuit"
mandatory = true
versionRange = "[2.2,3.0)"
ordering = "NONE"
side = "BOTH"
```

Register your theme from `FMLClientSetupEvent`:

```java
Themes.register(Themes.defaultTheme().as("mymod"));
```

Next: [a simple screen](../guides/simple-screen.md).
