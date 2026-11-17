# NeoForge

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
    implementation "dev.dryaides:minuit-neoforge-26.1.2:2.0.0"
}
```

Declare it in `neoforge.mods.toml`:

```toml
[[dependencies.mymod]]
modId = "minuit"
type = "required"
versionRange = "[2.0,3.0)"
ordering = "NONE"
side = "BOTH"
```

Register your theme from your client setup:

```java
Themes.register(Themes.defaultTheme().as("mymod"));
```

Next: [a simple screen](../guides/simple-screen.md).
