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

- Your hands work at whatever distance the sculpture is, reaching out to match
- Closed or cupped hand: catches strands and drags them along
- Open palm: slips through with a light stir, and lets go of anything you were holding (allow hand tracking when asked)
- Quick pinch or trigger: something new
- Pinch, hold and move: carry it around. It looks the same at any distance: bring it close and it shrinks to fit your hand
- Hold still and a few strands wind around your fingers. Flick to shake them off
- Two hands: resize it, up to room size
- Controller grip: play or pause

Forms, colors and styles drift through endless blends, each on its own clock, steering away from anything recent. **Cycle** sets the pace.

## Make music

Press **Make music**, then **XR**. The figure starts empty and is built from what you draw.

- Pinch the air and move: draws a line that loops. Higher is a higher note; slow is soft and sparse, fast is strong and quick
- Carry a line and let go: it stays there. Higher or lower shifts all its notes
- Pinch a line with both hands and pull apart or together: bigger and louder, or smaller and quieter
- Flick a line to throw it away
- Quick pinch on a line: work on it alone (below)
- Quick pinch on the light in the middle: changes the scale. There are five, all with five notes: major pentatonic, minor pentatonic, Egyptian, hirajoshi and insen
- Hold the light in the middle and move: up is harder, down is gentler, sideways goes from near and dry to dreamy and full of echoes
- Pinch the air with both hands at once: move or resize everything

Working on one line, with the rest quiet:

- Hold it and twist your right wrist: its sound (as drawn, voice, strings, glass, crisp, bass)
- Hold it and twist your left wrist: its speed (quarter, half, normal, double)
- Pinch a ring and move it up or down: one note
- Pull a ring off the line and let go: removes that note
- Quick pinch on the line, or on empty air: back to everything

The low line that appears with your first one is the base, and the chords follow it. Throw it out for no base, or twist any line to bass to use your own: it slows down to four long notes that follow its shape.

On a flat screen, drag to draw or carry, click a line to work on it, scroll for its sound and `Shift` + scroll for its speed. There is room for seven lines; an eighth replaces the oldest.

## Lantern Helper: follow any music app on Android

Web pages can't hear other apps, so `helper/` is a small Android app that can. It passes whatever the device is playing to Lantern Drift, on that device only. It saves nothing, and it answers only this site.

1. Install `lantern-helper.apk` from the [Releases page](https://github.com/evajurman/lantern-drift/releases/tag/helper) (uninstall an older copy first).
2. Start your music, open Lantern Helper and press **Start listening**. Android asks to share or record the screen, because that is how it hands over sound; the app never reads the picture. Some music apps keep their sound private, and the helper says so.
3. In Lantern Drift, on the same device, press **Device sound**, then **XR**.

GitHub builds the app on every change to `helper/`.

## Run it locally

    python -m http.server 8000

Then open http://localhost:8000. There is no build step.

## Hosting

GitHub Pages, from the root of the `main` branch.
