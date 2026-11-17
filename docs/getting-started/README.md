# Getting started

Pick your loader: [Fabric](fabric.md), [Forge](forge.md), [NeoForge](neoforge.md), [Paper](paper.md).

minuit is a mod the player installs. Your mod depends on it and never bundles it (no `include`, no
`jarJar`). Every build is on the Dryaides Maven (`https://maven.dryaides.com/releases`) as
`dev.dryaides:minuit-<loader>-<mc>:2.0.0`, for example `dev.dryaides:minuit-neoforge-26.1.2:2.0.0`, with a sources jar.
Modrinth's Maven will also carry it once the Modrinth page is live. Then read the [guides](../guides/README.md).
