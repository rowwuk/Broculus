# Broculus and Photon: findings

Covers the 1.16.5 branch of Broculus with the latest Photon, plus a check of 1.18.2 and 1.19.2 for the same bugs.
Paths are relative to `src/main/java/net/coderbot/iris/`.

## Summary

- The black screen with Photon on 1.16.5 is reproduced and fixed. The cause was per-buffer blending that stayed switched on.
- The audit found more bugs in custom uniforms, compute shaders and shader pack expressions. Those are fixed too.
- 1.18.2 and 1.19.2 had five of the same bugs. They are fixed, and both versions have now been run in-game.
- In-game testing turned up three more bugs, all fixed: invisible cutout blocks in the Nether (1.16.5), shaders switched off at startup with Distant Horizons (1.18.2, 1.19.2), and a crash without Embeddium (1.18.2).
- Embeddium needs no changes. All fixes are in Broculus and work with the latest Embeddium on all three versions.
- Nothing has been tested on a real GPU.
- One known problem remains: the first few frames after joining can be corrupted, then it clears by itself.

## Where the fixes are

All on `muimidev/broculus`, in these fix branches and in the main branch for each version.

| Version | Fix branch | Commit | State |
| --- | --- | --- | --- |
| 1.16.5 | `fix/photon-1.16.5` | `324085b2` | Tested in-game on a software renderer |
| 1.18.2 | `fix/shared-1.18.2` | `f7f27893` | Tested in-game on a software renderer |
| 1.19.2 | `fix/shared-1.19.2` | `dab1e99c` | Tested in-game on a software renderer |

`rowwuk/Broculus` does not have these until a pull request is opened and merged.

## The black screen

**Symptom:** the screen is black. Photon's history buffer, `colortex5`, is NaN in every pixel from the first frame, while `colortex0` holds no NaN but is all zero.

**Cause:** `gl/blending/BlendModeStorage.java`

1. Photon sets blending for single draw buffers, for example `blend.gbuffers_water.colortex13`. The mod applies this with `glEnablei` and `glBlendFuncSeparatei`.
2. Afterwards the mod restored only the global blend state, through Minecraft's `GlStateManager`.
3. `GlStateManager` skips the OpenGL call when its cached value already matches. The cache knows nothing about the per-buffer state, so that state could stay on.
4. A later pass that draws to several buffers then blended when it should have overwritten. Photon's `composite4` (TAA) writes buffers 0 and 5, so the leak hit `colortex5`.
5. TAA reads its own previous output, so the NaN carried over from frame to frame.

**Fix:** after per-buffer blending has been used, the mod now sets the blend state for all buffers directly, bypassing the cache.

**Evidence:** I ran the original branch with one fix swapped in at a time, without Rubidium.

| Build | `colortex5` |
| --- | --- |
| Original | All 409,920 pixels NaN, black screen |
| Original + previous-matrix fix only | Still all NaN |
| Original + blend fix only | No NaN |
| All fixes | No NaN |

Steps 3 and 4 come from reading the code. The table shows the blend fix is what cures it; I did not trace the individual OpenGL calls.

## Invisible blocks in the Nether (1.16.5)

**Symptom:** with Photon, lanterns, torches, glass, leaves, plants, iron bars, chains and dropped items are invisible in the Nether. They show normally in the Overworld. It happens with Embeddium, with Rubidium and with neither.

**Cause:** Minecraft 1.16.5 uses OpenGL's fixed-function alpha test, which looks at the alpha of the shader's first output. Photon stores packed light levels there. Without sky light that value is close to 0, so every pixel of a cutout block was thrown away. By the same logic it should also affect dark caves in the Overworld, but I did not test that.

**Fix:** shaders that test `alphaTestRef` themselves and declare their own outputs no longer get the fixed-function test. `alphaTestRef` now holds the game's actual threshold; before, it was never set. Shaders that write `gl_FragData` or `gl_FragColor` keep the old behaviour. This follows what the 1.18.2 branch does.

## Bugs only in 1.18.2 and 1.19.2

| Version | File | Problem | Fix |
| --- | --- | --- | --- |
| Both | `compat/dh/LodRendererEvents.java` | Distant Horizons 3.4.1 can finish starting on a worker thread. The shader pack was loaded there, failed with "Rendersystem called from wrong thread", and shaders stayed off | Loaded on the render thread |
| 1.18.2 | `pipeline/newshader/ExtendedShader.java`, `vertices/NormI8.java` | Used the JOML copy packaged inside Embeddium, so joining a world with shaders on crashed without Embeddium | Use Broculus's own copy, as 1.19.2 does |

## Other bugs fixed

### Also present in 1.18.2 and 1.19.2

The blend bug above is the fifth shared one.

| File | Problem | Fix |
| --- | --- | --- |
| `uniforms/custom/CustomUniforms.java` | Uniforms unused at startup were dropped for good, so programs created later got values that never updated | All uniforms are kept, and become active when a program needs them |
| `uniforms/MatrixUniforms.java` | "Previous frame" matrices were not set to a real value for the first frame | The first frame uses the current matrix |
| `gl/image/GlImage.java` | Integer images used linear filtering, which is invalid for them | Nearest filtering for integer formats |
| `parsing/IrisFunctions.java` | `min`/`max` ignored every value after the second; a chained `if` could evaluate its else branch several times; vector `==` and `!=` did not work | All corrected |

### Only in 1.16.5

| Area | Problem | Fix |
| --- | --- | --- |
| Rubidium terrain (`pipeline/SodiumTerrainPipeline.java`, `compat/sodium/impl/shader_overrides/`) | Custom uniforms were never sent to the terrain shaders | Sent when each terrain program is set up |
| `pipeline/DeferredWorldRenderingPipeline.java`, `Pass.use` | Uniform values were pushed into whichever program happened to be bound, causing `GL_INVALID_OPERATION` spam | Only pushed when the pass's own program is bound |
| Distant Horizons (`compat/dh/IrisLodRenderProgram.java`) | Custom uniforms were not sent to the LOD programs | Sent with the other uniforms |
| Distant Horizons (`gl/shader/ProgramCreator.java`) | Vertex attribute positions were left to the driver | Bound explicitly |
| Compute programs (`postprocess/`, pipeline) | Custom uniforms were not sent to them | Sent before each dispatch |
| `setup` and `shadowcomp` compute stages | Never run; Photon's coloured lights use both | Loaded and run |
| `postprocess/CompositeRenderer.java` | `blend.<program>` was ignored for composite programs | Applied |
| `shaderpack/ShaderProperties.java` | An invalid `image.` line was logged but still processed; `shadow.culling = reversed` was not recognised | Invalid lines are skipped; `reversed` is accepted and treated as the default |
| `shaderpack/ShaderPack.java` | `IRIS_FEATURE_*` names were not upper case | Upper-cased |
| Cleanup | Prepare and compute programs were not deleted with the pipeline | Deleted |

## Test results on 1.16.5

Tested with Minecraft 1.16.5, Forge 36.2.29 and Java 8, using a software renderer (Mesa llvmpipe) at 854x480. A test-only probe counted NaN pixels in Photon's buffers. It is not in the released code.

| Setup | Result |
| --- | --- |
| No Rubidium, original branch | Black screen |
| No Rubidium, all fixes | Renders, no NaN. Also checked in rain, at night, underwater, in the Nether and in the End |
| Rubidium 0.2.13, blend fix only | 4,493 OpenGL errors, NaN in the first frames, no block reflections in the water |
| Rubidium 0.2.13, all fixes | 0 errors, no NaN in the frames checked, reflections present |
| Rubidium + Distant Horizons 3.4.1 | Renders, 0 errors, NaN in the first frames only |
| Rubidium + Photon coloured lights | Renders, 0 errors |

The runs above were done before the Nether fix was added. The runs below, where they say "all fixes", include it.

### With Embeddium 0.3.18

| Setup | Result |
| --- | --- |
| Original branch | Black screen, NaN in all of `colortex5`, over 1,000 OpenGL errors |
| Blend fix only | Renders, but thousands of OpenGL errors |
| All fixes | Renders, 0 errors, in the Overworld, in snowfall and in the Nether |
| All fixes + Distant Horizons 3.4.1 | Renders, 0 errors, in the Overworld and the Nether |

## Test results on 1.18.2 and 1.19.2

Forge 40.2.17 and 43.2.23 with Java 17, same renderer and probe.

| Version | Setup | Result |
| --- | --- | --- |
| 1.18.2 | Original, no Embeddium | Crash on joining |
| 1.18.2 | Original, Embeddium 0.3.10 | Renders. NaN in frames 2 and 3 only, so no permanent black screen |
| 1.18.2 | Fixed, no Embeddium, and with Embeddium 0.3.10 | Renders in the Overworld, rain at night, the Nether and the End |
| 1.18.2 | Fixed, Embeddium 0.3.18 + Distant Horizons 3.4.1 | Renders in the Overworld and the Nether |
| 1.19.2 | Original, Embeddium 0.3.18.1 + Distant Horizons 3.4.1 | Shaders off after startup |
| 1.19.2 | Fixed, Embeddium 0.3.18.1 | Renders in the Overworld, rain at night, the Nether and the End |
| 1.19.2 | Fixed, Embeddium 0.3.18.1 + Distant Horizons 3.4.1 | Renders in the Overworld |
| 1.19.2 | Fixed, no Embeddium | Renders in the Overworld and the Nether |

On 1.18.2 with Embeddium, each world join or dimension change can log `GL_INVALID_OPERATION in glUnmapBuffer(no buffer bound)`. The original does this too, and nothing visible goes wrong. The original 1.19.2 was not run without Distant Horizons.

## Limits of these tests

- The Rubidium and Distant Horizons runs used the built mod jar in a real Forge install. The first 1.16.5 runs without Rubidium used the development client; everything on Embeddium, 1.18.2 and 1.19.2 used real Forge installs. The final 1.16.5 build was also checked in the Nether without Embeddium.
- The game ran at a few frames per second, so flicker, motion and performance were not judged.
- Distant Horizons was checked with nearby terrain only, not far-away LODs.
- The original 1.16.5 branch was not run with Rubidium, Distant Horizons or coloured lights.
- Thunderstorms were not tested.
- In my test scene, high up at cloud level, a haze over the platform comes and goes between runs on every version. It follows chunk loading, and shows up with and without the fixes. It looks like Photon's cloud history, but I did not trace it.
- Photon's `d4a_generate_sky_sh.csh` was changed in the test copy from 256 to 128 samples. The original needs about 36 KB of compute shared memory and this renderer allows 32 KB. 32 KB is also the minimum OpenGL guarantees, so a GPU offering only that would reject the shader too.

## Still open

1. **Corrupted first frames.** `colortex5` can be NaN in frames 2 and 3 and is clean by frame 15. It happens in some runs and not others, on 1.16.5 and 1.18.2, with and without Distant Horizons. Cause unknown. I tried giving Photon an empty depth texture until Distant Horizons had drawn; it made no difference, so I removed it.
2. **Missing uniforms:** `currentRenderedItemId`, `dhModelView` and `dhModelViewInverse` are not provided.
3. **`shadowcomp` fragment programs** are not run, only compute ones.
4. **Compute shaders skip the GLSL compatibility rewriting** that other shaders get.
5. **Expressions:** `round` is missing, and chained `if` with more than three arguments does not work for vectors.
6. **`BIOME_*` constants** are missing. Photon only uses them on Minecraft 1.21.2 and later.
7. **`ShadowRenderer.renderPlayerEntity`** has an early return that skips a profiler `pop`. This affects profiling only.
8. **Night clouds** looked bright shortly after I jumped the time to midnight. It may just be history building up slowly at a low frame rate. Not investigated.

## Notes for developers

- The README already recommends Embeddium. It registers itself as `rubidium` too, and on 1.16.5 the terrain shader hooks Broculus uses are the same in both. Declaring it as a dependency is optional: every version now also runs without it.
- The development client crashes with Rubidium on 1.16.5. `MixinChunkProgram` names its targets by their production names, so it cannot match in a dev run. Test Rubidium with the built jar in a real Forge install.
- The 1.16.5 build needs `DistantHorizons-3.4.1-1.16.5-fabric-forge.jar` in the folder above the repo. I built it with JDK 17.
- `gradlew` is not marked executable on 1.18.2 and 1.19.2. Use `bash ./gradlew`.

## What to do next

1. Get the three fix branches into `rowwuk/Broculus`.
2. Try the jars on a real GPU with Embeddium and Distant Horizons, including far-away LODs.
