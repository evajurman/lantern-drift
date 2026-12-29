# How the music works

The music theory, math and design decisions behind [Lantern Drift's music maker](https://evajurman.github.io/lantern-drift/music/).

You draw a line, it loops, and it sounds good whether or not you know any music. This page explains why. You don't need music theory to read it, and there are things to try along the way.

This describes the version for a regular screen. The glasses version follows the same rules, and [the differences are at the end](#in-the-glasses).

**Contents**

- [The rules](#the-rules)
- [Turning a line into notes](#turning-a-line-into-notes)
- [Why it's hard to play a wrong note](#why-its-hard-to-play-a-wrong-note)
- [The bass is in charge](#the-bass-is-in-charge)
- [Loops that don't line up](#loops-that-dont-line-up)
- [Lines that answer themselves](#lines-that-answer-themselves)
- [One light, eight bands](#one-light-eight-bands)
- [Making instruments out of math](#making-instruments-out-of-math)
- [Why quiet instruments don't get lost](#why-quiet-instruments-dont-get-lost)
- [The spinning rings](#the-spinning-rings)
- [Things we tried and dropped](#things-we-tried-and-dropped)
- [What it can't do](#what-it-cant-do)
- [In the glasses](#in-the-glasses)

## The rules

1. **If you hear it, you can see it.** An early version added a hidden band behind your first line. It sounded great and felt like cheating. Now every part has a shape on the screen, and you add the parts yourself.
2. **Drawing is playing.** Height is pitch, and the movement of your hand is the rhythm. There is no separate step where you enter notes.
3. **Hard to sound bad, easy to sound different.** The system limits which notes exist, not what you do with them.
4. **Your choices stay yours.** Edit a drum pattern and it survives a change of style. Move a bass note and it survives a change of scale.
5. **No recordings.** Every sound is calculated when you open the page. There isn't an audio file anywhere in the project.

## Turning a line into notes

Time is cut into **steps**, sixteen to a bar. At a tempo of `B` beats per minute, one step lasts

```math
U = \frac{15}{B} \text{ seconds}
```

In Rock, that runs from about 179 ms at its gentlest to 95 ms at its hardest.

**When a note happens.** You get a new note each time your hand has traveled 14% of the shorter side of the picture. Notes snap to the nearest step, so slow drawing gives long, sparse notes and fast drawing gives busy ones. Drawing faster also makes them a little louder. If you hold still, a note sounds once a bar.

**Which note it is.** Height is divided into 15 scale steps. Scale step `d` becomes a pitch like this:

```math
m = 50 + 12\left\lfloor \frac{d}{5} \right\rfloor + s_{d \bmod 5} \qquad\qquad f = 440 \cdot 2^{(m-69)/12} \text{ Hz}
```

Here `s` is the five-note scale and `m` is a MIDI note number. (The six-note blues scale divides by 6 instead of 5.) 50 is the D below middle C, and every scale in the system starts on D.

**How long it loops.** When you let go, the length rounds up to a whole number of beats, from 2 to 16.

> **Try this:** draw the same shape twice, once slowly and once fast. The tune is similar, but the rhythm is completely different.

## Why it's hard to play a wrong note

Two intervals cause most of the clashing in Western music: the **semitone** (two neighboring piano keys) and the **tritone** (six semitones, the siren sound). A normal seven-note major scale contains both. Remove two notes and you can lose every one of them.

That is what a **pentatonic** scale does. There are five of those to choose from, plus one six-note scale:

| Scale | Notes used here | Any semitones or tritones? |
|---|---|---|
| Major pentatonic | D E F♯ A B | None |
| Minor pentatonic | D F G A C | None |
| Egyptian | D E G A C | None |
| Hirajoshi | D E F A B♭ | Both |
| Insen | D E♭ G A C | Both |
| Hexatonic blues | D F G A♭ A C | Both |

In the first three, any note can sound against any other note without a harsh clash. That's why random drawing works.

**Those three are secretly the same scale.** Each is the same pattern of gaps, started from a different place. The Egyptian notes here are C major pentatonic, and the minor notes are F major pentatonic. What changes is which note feels like home.

**The last three break the rule on purpose.** Hirajoshi and Insen are named after Japanese tunings. The tense intervals are what give them their color, so they sound moodier and are easier to push into a clash. Scale names vary between books, so go by the notes in the table.

**The blues scale is one note away from safe.** Take the minor pentatonic and squeeze an A♭ between G and A. That's the **blue note**, a tritone above home and a semitone from both neighbors. It sounds best in passing, on the way to somewhere else, so quick wavy lines suit this scale better than long held notes.

> **Try this:** draw a line, then click the middle light to go through the scales. The shape stays the same and the mood changes.

## The bass is in charge

The low line under the rings has four notes, one per bar. Each brings a chord along, so moving one note changes the harmony of a whole bar.

This works because the ear tends to hear the lowest note as the foundation. Play F and A over a low D, and it sounds like D minor. Move only that low note to F, and the same two notes sound like F major.

Every five-note scale has a list of eight bass notes and a chord for each. The list allows one note that isn't in the melody scale. In minor pentatonic it is B♭, which gives you the B♭ and G minor chords that five notes alone can't make. Eight choices in four places makes 8⁴ = **4,096 progressions**, and every one uses chords chosen to fit the scale.

**Blues has its own chords.** D, G, A and B♭ become seventh chords, and those contain notes the scale doesn't. The D7 chord has an F♯ while the melody has an F, a semitone apart. By the usual rules that's a clash. In blues, that rub between major chords and a minor melody is a big part of the sound.

> **Try this:** choose the Hexatonic blues scale, turn on chords, and drag the bass line to D, G, D, A. Pull the light toward Folk or Funk and draw something wavy.

The upper notes of a chord also stay near those of the next one instead of leaping around. Musicians call this **voice leading**, and it's why the changes feel smooth.

When you change scale, each bass note moves to the nearest one allowed, but your original choice is remembered. Go all the way around the scales and your progression comes back exactly.

**If you give one of your own lines the bass sound, it takes over.** The chords then follow whatever it is playing.

Each style starts with a progression of its own:

| Style | Chords | In Roman numerals |
|---|---|---|
| Folk | D · G · Bm · A | I – IV – vi – V |
| Orchestra | Dm · B♭ · F · Am | i – VI – III – v |
| Lo-fi | Gmaj7 · F♯m7 · Bm7 · A9 | IV – iii – vi – V |
| Funk | Dm7 · Dm7 · G9 · G9 | i – i – IV – IV |
| Rock | Dm · F · C · G | i – III – VII – IV |
| Synthwave | Dm · B♭ · F · C | i – VI – III – VII |
| House | Dm9 · B♭maj7 · Gm7 · Am7 | i – VI – iv – v |
| 8-bit | D · Bm · G · A | I – vi – IV – V |

Three things to listen for:

- **Lo-fi never plays its home chord.** The progression circles D without landing on it, which is part of why it feels unresolved and dreamy.
- **Funk stays put.** Two chords, two bars each, and the interest is in the rhythm.
- **8-bit borrows from doo-wop.** Its progression was everywhere in 1950s pop.

> **Try this:** turn on chords, then drag just the last bass note up and down. Listen to how it changes the feeling of starting over.

## Loops that don't line up

Each line loops at its own length, a technique known as **polymeter**. Two lines of 6 and 10 beats only start together again after 30, so the combination keeps shifting even though each line repeats exactly.

The wait is the **least common multiple** of the lengths. Add a 16-beat line and it becomes 240 beats, which is 60 bars, or two minutes at 120 beats per minute.

There is room for seven lines, and each can be 2 to 16 beats long. The longest possible wait comes from lengths of 2, 5, 7, 9, 11, 13 and 16:

```math
\text{lcm}(2,5,7,9,11,13,16) = 720{,}720 \text{ beats}
```

At 120 beats per minute, that is **about 100 hours** before the lines line up again.

Since every length is a whole number of beats, the lines always agree on where the beat is. Only the longer pattern drifts.

## Lines that answer themselves

Looping gets stale, so lines take turns varying. For four bars at a time, a second strand peels off a line and plays something extra. After everyone has had a turn, there are four plain bars before it starts over.

| Answer | What it plays |
|---|---|
| Harmony above | The same tune, two scale steps up |
| Harmony below | The same tune, three scale steps down |
| Echo | The same tune an octave up, three steps later |
| Notes in between | An extra note halfway through each long one, pitched between its neighbors |

**Why two up and three down?** In the three gentlest scales, two steps up is always a perfect fourth or a major third. Three steps down is always a perfect fifth or a minor sixth. Those are all intervals people have used for harmony for centuries, so the answer never needs to check whether it fits.

It isn't a coincidence that both work. Five scale steps make an octave in these scales, so two up and three down reach **the same note, an octave apart**. The app makes use of that: if a low harmony would fall off the bottom of the range, that note goes two up instead, and it still fits.

The blues scale has six steps to the octave, so the trick breaks: three steps down from D would land on the tritone. There, harmonies are worked out as if the blue note weren't in the scale, and the blue note borrows the harmony of the note below it. Every note ends up with a third, fourth, fifth or sixth again.

**Why three steps for the echo?** Three sixteenths is a dotted eighth note, a favorite delay setting for guitarists. It falls between the beats, so the echo fills the gaps instead of landing on top of the tune. The echo effect in the mix uses the same timing.

These extra notes aren't ones you drew, so rule 1 matters here. The strand is a different color, has a label, and lights up on each note it adds. **Answers** turns them off.

## One light, eight bands

The light in the middle controls two things at once. The **direction** you pull it picks a style, and the **distance** sets the energy, `e`, from 0 to 1.

Energy isn't volume. It changes how the band plays:

- **Tempo** moves through the style's own range. Rock covers 84 to 158 beats per minute. House stays between 112 and 130, because house at 80 isn't house.
- **Drums** have a gentle version and a hard version, each written as sixteen digits for how strongly to hit. The app blends between them and drops anything too faint:

  ```
  Rock kick, gentle   7.......5.5.....
  Rock kick, hard     9..6..8.9.6...8.
  ```

  Extra hits fade in as you push, instead of a new loop suddenly switching on.
- **Instruments** can swap. Rock chords start on a clean guitar and become distorted power chords. Orchestra moves from held strings to short, sharp ones.

Styles also differ in feel:

- **Swing** delays every second step. In Lo-fi the delay is 30% of a step, giving pairs of steps a long-short lilt. Rock has none.
- **Pumping** is the breathing sound in House. Each kick ducks the bass and chords, by up to 60% at full energy, and they swell back before the next one.
- **Room** is how much echoing space surrounds the band. Orchestra has the most, and 8-bit has none.

Why use power chords in Rock? Distortion multiplies notes together and creates new ones, which turns full chords to mud. A power chord is only a root, a fifth and an octave, so what distortion adds mostly fits.

## Making instruments out of math

There are 29 pitched instruments and 19 drum sounds, and all of them are calculated. A few of the recipes:

- **Guitar, banjo, harp and electric bass** use the **Karplus–Strong** method. Fill a short loop with random noise, then go around it, averaging neighboring values a little each time. High frequencies die first, just as on a real string. The loop's length sets the pitch: `sample rate ÷ frequency`.
- **Electric piano** is **FM synthesis**. One sine wave wobbles the phase of another, and the wobble fades quickly, so each note starts bright and mellows.
- **Piano** is up to eleven sine waves. Real strings are stiff, which pushes their overtones slightly sharp, so overtone `n` sits at `n × √(1 + 0.0004 n²)` instead of exactly `n`. That slight mismatch is part of what makes a piano sound like a piano.
- **Organ** adds eight sine waves at the ratios of a Hammond's drawbars.
- **Bells** use overtones at 1, 2.76, 5.4 and 8.9 times the note. Those are close to the ratios of a freely ringing metal bar, and they don't fit a normal harmonic series, which is why bells sound a little out of tune with themselves.
- **Violin and voices** start as a buzzy wave, then pass through fixed resonances. Those peaks stay put as the pitch moves, as they do in a wooden body or a throat.
- **The 8-bit bass** is a triangle wave rounded to about sixteen levels, like the stepped triangle on 1980s consoles.
- **Synthwave's snare** is a long burst of noise cut off abruptly, imitating the gated reverb of 1980s records.
- **The timpani** settles on D, the home note of every scale.

Sounds are made once for every third semitone, then sped up or slowed down slightly to reach the notes between. Once everything has loaded, no note is shifted by more than one semitone, so the character holds. That comes to 366 short sounds, calculated on a separate thread so the picture never stutters.

## Why quiet instruments don't get lost

Different sounds at the same signal level don't sound equally loud. So every pitched instrument is measured and matched in advance, using its loudest 0.3 seconds, with low frequencies counted for less because ears are less sensitive to them.

The volume control follows a curve, since hearing responds to ratios rather than differences. For a slider position `z` from 0 to 1:

```math
\text{gain} = 0.22 \cdot 10^{1.05z}
```

Every equal move of the slider is an equal change in decibels, across a range of 21 dB.

## The spinning rings

Drums, bass and chords are rings of sixteen dots, one trip around per bar. The top is the start of the bar.

While they play, each ring tumbles in 3D. It turns by an angle θ around an axis lying in its own plane. Split a point into the part along the axis, `a`, and the part across it, `b`:

```math
(a,\ b,\ 0) \rightarrow (a,\ b\cos\theta,\ b\sin\theta)
```

The last number is depth. With `R` as the size of the figure and `z` the depth, things are drawn larger as they come closer:

```math
\text{scale} = \frac{2.6R}{2.6R - z}
```

The spin is locked to the music. Drums turn over every 4 bars, bass every 6 and chords every 8, so those turns only meet every 24 bars. It's the polymeter idea again, for the eyes. Each axis also slowly drifts, so the view is different even then.

The rings lie flat when your mouse comes near, because dots that move are miserable to click. They also stay flat if your device is set to reduce motion.

## Things we tried and dropped

| Idea | Why it went |
|---|---|
| A band that joined in by itself | Sounded good, but felt like cheating |
| Thinning out notes when things got busy | It felt like the app was dropping notes |
| Dark to bright as a main control | It changed the tone, not the feeling |
| A "swarm" control that multiplied notes | Glitchy, and too heavy to run smoothly |
| Pulling a line with both hands for volume | Hard to time |
| Moving a line closer for volume | You also move lines just to put them somewhere |
| An undo button | Throwing a line off the screen is more fun |

The pattern behind most of these: **one gesture should mean one thing**, and nothing should happen that you can't trace back to something you see.

## What it can't do

The same limits that make it hard to sound bad also rule things out:

- **You can't play "Happy Birthday."** The tune needs all seven notes of a major scale, and no scale here has more than six.
- **There are no key changes.** Everything is built on D.
- **Everything is in 4/4.** Lines can loop at odd lengths, but the band counts in fours.

## In the glasses

The XR version uses the same scales, styles, chords and answers. The differences come from using hands instead of a mouse:

- **Distances are real.** A note plays about every 4.5 cm of hand travel, and there are 19 pitches instead of 15.
- **Wrists are dials.** With a line selected, twisting your right wrist changes its sound and your left changes its speed. Each click takes about 22° or 27°, and going back takes a deliberate turn the other way, so a small wobble doesn't flicker between two settings.
- **The nearest thing wins.** Pinches are imprecise, so controls glow before you grab them, and whatever is closest to your fingers is what you get.
- **Throwing is a speed test.** Let go of a line while your hand is moving faster than 0.8 meters per second and it flies away. Slower than that, and it stays where you put it.
- **Rings open up.** Closed, they're only a couple of centimeters apart. Pinch one and it spreads out wide enough to edit.

---

Want to poke at it? The whole music maker is one file with no build step: [`music/index.html`](music/index.html). The styles are written as plain text patterns near the top, so adding a ninth would be a good place to start.
