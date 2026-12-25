# Lantern Drift

A music visualizer that runs in the browser and installs as an app. Play one of three built-in tracks, open your own audio files, or turn on the mic and let it react to the room.

Mic sound is analyzed live on the device. It is never recorded, played back or uploaded.

## Music

The built-in tracks are original and generated live in the browser, with no audio files:

- **Lantern**: mid-tempo and hazy
- **Tidewater**: slow and soft
- **Livewire**: fast and driving, with a lead melody

## Controls

- **Prev** and **Next** step through the built-in tracks, then any files you opened
- **Cycle** sets how often the look changes; far left is off
- `Space` play or pause, `N` next look, `F` full screen, `X` XR

## XR

On glasses or a headset with WebXR, open the page in its browser and press **XR**. XR has its own 3D scene: strands that knot, link and weave through each other and leave silky trails, wireframe versions of your hands, and the last second of sound running along the strands. See-through and passthrough devices show it in the room; closed headsets show it on black.

- Stretch your arm out: a ghost hand reaches further than your own
- Closed or cupped hand: catches strands and drags them along
- Open palm: slips through with a light stir, and lets go of anything you were holding (allow hand tracking when asked)
- Quick pinch or trigger: something new
- Pinch, hold and move: carry it around. Bring it close and it shrinks to fit your hand
- Up close, hold still and a few strands wind around your fingers. Flick to shake them off
- Two hands: resize it, up to room size
- Controller grip: play or pause

Forms, colors and styles drift through endless blends, each on its own clock, steering away from anything recent. **Cycle** sets the pace.

## Lantern Helper (experiment)

`helper/` is a small Android app that checks whether a device can share the sound other apps are playing, so the visuals could follow any music app. GitHub builds it on every change and puts the result on the [Releases page](https://github.com/evajurman/lantern-drift/releases/tag/helper). It records nothing and sends nothing.

## Run it locally

    python -m http.server 8000

Then open http://localhost:8000. There is no build step.

## Hosting

GitHub Pages, from the root of the `main` branch.
