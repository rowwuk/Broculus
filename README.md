# Broculus

Broculus is an unofficial fork of [Oculus](https://github.com/Asek3/Oculus) (itself an unofficial fork of [Iris](https://github.com/IrisShaders/Iris)) that backports support for **Distant Horizons and shaders working together**.

## Disclaimers
- Broculus is an experimental mod - many things may break.
- Broculus is not a true Iris backport - only essential/minimum features were brought over for DH+shaders to work without crashing.
- Broculus spoofs its `modId` to `oculus`, and `mod_version` to `1.8.0` in order to cooperate with Distant Horizons.
- Broculus is not compatible with OptiFine. (It's not like OptiFine supports DH+shaders anyway)

## Setup

Do not install alongside Oculus - Broculus replaces it.

- Tested DH version: 3.4.1 (latest as of writing)
- Tested shaderpack: [Complementary Shaders - Unbound](https://www.curseforge.com/minecraft/shaders/complementary-unbound)

| Version | Requirements | Functionality | Tested on |
| --- | --- | --- | --- |
| 1.20.1 | Oculus (already is 1.8.0, no need for Broculus) + Embeddium | ✅ | Monifactory |
| 1.19.2 | Broculus + Embeddium | ✅ | Vanilla, Stacia 2 Expert |
| 1.18.2 | Broculus + Embeddium | ❌ WIP | - |
| 1.16.5 | [Oculus DH3 Compat](https://modrinth.com/mod/oculus-dh3-compat) | ⚠️ (only DH 3.2.3) | Vanilla |
| 1.12.2 (CleanRoom) | Actinium + CR dependencies | ✅ | E2E (disable Nothirium, Naughtirium, Alfheim, RenderLib) |
| 1.12.2 (non-CR) | ? | ❌ | - (Probably best solution is to convert your modpack to CleanRoom) |
| 1.7.10 | Angelica | ✅ | GregTech: New Horizons |

## Issues
Do not report issues to Oculus or Iris teams, this mod is not affiliated with them!
... Actually do not report issues whatsoever because idk how it works; it's vibecoded.

## Credits
- [Asek3](https://github.com/Asek3) for [Oculus](https://github.com/Asek3/Oculus)
- [Iris Team](https://github.com/IrisShaders) ([coderbot](https://github.com/coderbot16), [IMS](https://github.com/IMS212), [Justsnoopy30](https://github.com/Justsnoopy30)) for [Iris](https://github.com/IrisShaders/Iris)
- [qc58](https://github.com/fangyu-mc) for 1.16.5 branch base

## License

[LGPL-3.0 license](https://github.com/rowwuk/Broculus/blob/1.19.2/LICENSE)