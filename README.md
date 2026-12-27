# Broculus

Broculus is an unofficial fork of [Oculus](https://github.com/Asek3/Oculus) (itself an unofficial fork of [Iris](https://github.com/IrisShaders/Iris)) that backports support for **Distant Horizons and shaders working together** to major Forge modding versions of Minecraft.

## Disclaimers

- Broculus spoofs its `modId` to `oculus`, and `mod_version` to `1.8.0` in order to cooperate with Distant Horizons.
- Broculus is an experimental mod - some things may break.
- Broculus is not a true Iris backport - only essential features were brought over for DH + shaders to work without crashing.
- Broculus is not compatible with OptiFine. (It's not like OptiFine supports DH + shaders anyway)
- Broculus was made with AI tools (DeepSeek V4.1 Flash + Claude Opus 5.6).

## Setup

Do not install alongside Oculus - Broculus replaces it.

- Tested Distant Horizons version: 3.5.0 (latest as of writing)
- Tested shaderpacks: [Complementary Shaders - Unbound](https://modrinth.com/shader/complementary-unbound), [Bliss](https://modrinth.com/shader/bliss-shader), [Photon](https://modrinth.com/shader/photon-shader)

| Version            | Requirements                                                    | Functionality | Tested on                                                          |
| ------------------ | --------------------------------------------------------------- | ------------- | ------------------------------------------------------------------ |
| 1.20.1             | Oculus (already is 1.8.0, no need for Broculus) + Embeddium[^1] | ✅            | Monifactory                                                        |
| 1.19.2             | Broculus + Embeddium[^1]                                        | ✅            | Vanilla, Stacia 2 Expert, E9E[^2]                                  |
| 1.18.2             | Broculus + Embeddium[^1]                                        | ✅            | Vanilla, Ragnamod VII[^2]                                          |
| 1.16.5             | Broculus + Embeddium[^1]                                        | ✅            | Vanilla, The Decursio Project                                      |
| 1.12.2 (CleanRoom) | Actinium + CR dependencies                                      | ✅            | E2E (disable Nothirium, Naughtirium, Alfheim, RenderLib)           |
| 1.12.2 (non-CR)    | ?                                                               | ❌            | - (Probably best solution is to convert your modpack to CleanRoom) |
| 1.7.10             | Angelica                                                        | ✅            | GregTech: New Horizons                                             |

[^1]: Embeddium supersedes Rubidium, but the latter may still install as a dependency with some mod(pack)s, if possible - disable it.

[^2]: Custom dimensions (such as Twilight Forest) do not work well with Distant Horizons - in **_Advanced options → World Generator_** set **_Chunk Generator Mode_** to **_Pre-Existing Chunks only_**

## Issues

Do not report issues to Oculus or Iris teams, this mod is not affiliated with them!  
... You _can_ report issues here, but expect the solutions to be vibecoded too.

## Credits

- [Asek3](https://github.com/Asek3) for [Oculus](https://github.com/Asek3/Oculus)
- [Iris Team](https://github.com/IrisShaders) ([coderbot](https://github.com/coderbot16), [IMS](https://github.com/IMS212), [Justsnoopy30](https://github.com/Justsnoopy30)) for [Iris](https://github.com/IrisShaders/Iris)
- [qc58](https://github.com/fangyu-mc) for 1.16.5 branch base
- [muimidev](https://github.com/muimidev) for Photon fixes
- [Noto Emoji](https://github.com/googlefonts/noto-emoji) for broccoli emoji

## License

Licensed under LGPL-3.0. See [LICENSE](https://github.com/rowwuk/Broculus/blob/1.19.2/LICENSE) for details.
