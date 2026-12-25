# Lantern Drift

A music visualizer that runs in the browser and installs as an app. Play the built-in loop, open your own audio files, or turn on the mic and let it react to the room.

Mic sound is analyzed live on the device. It is never recorded, played back or uploaded.

## Controls

- **Cycle** sets how often the look changes; far left is off
- `Space` play or pause, `N` next look, `F` full screen, `X` XR

## XR

On glasses or a headset with WebXR, open the page in its browser and press **XR**. XR has its own 3D scene: strands that knot, link and weave through each other and leave silky trails, wireframe versions of your hands, and the last second of sound running along the strands. See-through and passthrough devices show it in the room; closed headsets show it on black.

- Stretch your arm out: a ghost hand reaches further than your own
- Reach in and sweep: your hands catch strands, drag them along, and let them drift back (allow hand tracking when asked)
- Quick pinch or trigger: next form
- Pinch, hold and move: carry it around
- Two hands: resize it, up to room size
- Controller grip: play or pause

## Run it locally

    python -m http.server 8000

Then open http://localhost:8000. There is no build step.

## Hosting

GitHub Pages, from the root of the `main` branch.
