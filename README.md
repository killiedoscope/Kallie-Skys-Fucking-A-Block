# Kallie-Skys-Fucking-A-Block

KSFAB 1.1.0 targets Minecraft 1.21.1 with NeoForge 21.1.265.

## Build and host the Packwiz files

Run `packwiz refresh` from the repository root after changing pack content. On
Windows, use `.\packwiz.exe refresh` if you have Packwiz in the repository folder.
Run `python3 tools/build_pack_assets.py` with Python 3.12 or later to validate the
hashes and build `pack-assets/`.

For Cloudflare Workers Builds, use the repository root, the `main` production
branch, `python3 tools/build_pack_assets.py` as the build command, and
`npx wrangler deploy` as the deploy command. Wrangler serves the generated
`pack-assets/` directory. Use the public HTTPS URL ending in `/pack.toml`
after deployment.

## Client updates

In the distributed Prism instance, put the Packwiz bootstrap JAR in the Minecraft
folder and set the pre-launch command below. Replace the example URL with the
published pack URL. Prism runs the installer before each launch.

```sh
"$INST_JAVA" -jar packwiz-installer-bootstrap.jar https://HOST/pack.toml
```

Verify a clean client install and a pre-launch update before distributing
the launcher profile. For a future Warp rollout, validate the same URL with
`packwiz-installer-bootstrap.jar -g -s server` in a separate server test
instance before touching the live server.
