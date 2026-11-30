# Airk's Sven Solver 0.8.1

<img src="src/main/resources/assets/svensolver/icon.png" alt="Airk's Sven Solver wolf icon" width="80" height="80">

## Getting started

Standalone Fabric mod for Minecraft 26.2 and Java 25. Download the JAR below, replace your previous solver JAR in the instance’s mods folder, and restart Minecraft. Fabric API is required. Open **`/svensolver`** to change the style, color, turn cue, or HUD size. Existing solver settings are imported on first launch.

[Download the 0.8.1 JAR](https://raw.githubusercontent.com/VK-Airk/Kitagwa-CA/main/airks-sven-solver/AirksSvenSolver-0.8.1-mc26.2.jar) · [Player and source guide (PDF)](AirksSvenSolver-Guide.pdf)

## Highlight

Before the first possession the box follows the visible Packmaster Soul. Overlapping wolves can retain the body previously matched to the same label. During visible P1 takeoff the box can switch directly to a chief. The redstone supplies a fallback when the Soul cannot be drawn. P2 follows the redstone and P3 highlights the Soul directly. During a brief hologram gap the box can follow the same visible wolf for up to six ticks.

The full-height styles are Box (outline), Filled (20% face opacity), and Solid (72% face opacity). Footprint marks the base. A uniquely matching visible wolf supplies the box dimensions. A marker without a unique body gets a wolf-sized box beneath it.

## Prediction and HUD

P1 precedes Dematerialization. The displayed HP thresholds are 66% for P2 and 33% for P3. P1 uses consecutive visible samples of the Soul or its marker. After a rise of 0.075 blocks and a horizontal displacement of 0.025 blocks, it compares the takeoff heading with the actual bearings of nearby chiefs. Chiefs still within 1.5 blocks of the launch point are excluded from heading guesses. The best candidate must fall within 30 degrees and beat the runner-up by 20 degrees. An ambiguous heading can resolve as more of the path becomes visible. A visible jump can identify one chief within a block of its endpoint. A gradual landing can also correct a first guess when the cue settles within 0.7 horizontal blocks of a single chief at a compatible height. Provisional marks expire after 20 ticks. A confirmed mark can follow the chief until the tracked cue visibly separates. More than four chiefs in range suppresses the guess.

P1 and P2 each issue at most one camera-relative turn cue per phase. FRONT, BACK, LEFT, or RIGHT uses the camera direction when issued and expires after 40 client ticks. A confirmed P1 endpoint can correct an active amber estimate using the original camera direction and expiry. The HUD can be scaled from 75% to 200%.

## Build and test

The release includes AirksSvenSolver-Guide.pdf with the player controls, phase-skip example, source and method reference, performance results, and troubleshooting. The direct P1-to-P3 transition clears possession state as soon as the next readable Soul health label reaches the final phase.

Run ./build.ps1 in PowerShell 7 with JDK 25 and a Prism instance containing Minecraft 26.2 and Fabric API. The build compiles the mod, runs the assertions, and writes the JAR to dist.

The seeded P1 test uses four wolves, one per region, at random radii of 6 to 14 blocks. The launch point can be offset by up to 1.5 blocks on each horizontal axis. Each trial tests the first measurable heading against an independently chosen target. The routine reports correct, incorrect, and withheld first guesses for two noise levels. These are geometry simulations. Live server flight paths, entity discovery, occlusion, and render timing need in-game verification.
