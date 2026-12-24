# Lantern Drift

A music visualizer that runs in the browser and installs as an app. Play the built-in loop, open your own audio files, or turn on the mic and let it react to the room.

Mic sound is analyzed live on the device. It is never recorded, played back or uploaded.

## Controls

- **Cycle** sets how often the look changes; far left is off
- `Space` play or pause, `N` next look, `F` full screen, `X` XR

## XR

On glasses or a headset with WebXR, open the page in its browser and press **XR**. See-through and passthrough devices show the visuals floating in the room; closed headsets surround you with them. Pinch, or pull the trigger, for the next look. Squeeze a controller grip to play or pause.

## Run it locally

    python -m http.server 8000

Then open http://localhost:8000. There is no build step.

## Hosting

GitHub Pages, from the root of the `main` branch.
