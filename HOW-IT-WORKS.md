# How the music works

The music theory and math behind [Lantern Drift's music maker](https://evajurman.github.io/lantern-drift/music/).

- [Lines to notes](#lines-to-notes)
- [Scales](#scales)
- [Bass and chords](#bass-and-chords)
- [Loop lengths](#loop-lengths)
- [Answers](#answers)
- [Families](#families)
- [Solos](#solos)
- [Styles and energy](#styles-and-energy)
- [Instruments](#instruments)
- [Loudness](#loudness)
- [Reverb](#reverb)
- [Crossing between songs](#crossing-between-songs)
- [Rings](#rings)
- [Limits](#limits)

## Lines to notes

Time is divided into steps, sixteen to a bar. At `B` beats per minute, one step lasts:

```math
U = \frac{15}{B} \text{ seconds}
```

- **Rhythm:** hand movement sets the rhythm. A note plays each time your hand has moved 14% of the picture's shorter side, snapped to the nearest step. Faster drawing gives more notes, slightly louder. Holding still gives one note per bar.
- **Pitch:** height is divided into 15 scale steps. For scale step `d`, in a scale `s` with `n` notes:

```math
m = 50 + 12\left\lfloor \frac{d}{n} \right\rfloor + s_{d \bmod n} \qquad\qquad f = 440 \cdot 2^{(m-69)/12} \text{ Hz}
```

`m` is a MIDI note number. 50 is the D below middle C, and every scale starts on D.

- **Length:** when you let go, the loop rounds up to a whole number of beats, from 2 to 16.

## Scales

Most harsh clashes come from two intervals: the semitone (1 semitone apart) and the tritone (6 apart). A seven-note major scale contains both. The first three scales here contain neither, so any two of their notes can sound together.

| Scale | Notes | Semitones or tritones |
|---|---|---|
| Major pentatonic | D E F♯ A B | None |
| Minor pentatonic | D F G A C | None |
| Egyptian | D E G A C | None |
| Hirajoshi | D E F A B♭ | Both |
| Insen | D E♭ G A C | Both |
| Hexatonic blues | D F G A♭ A C | Both |

The first three are the same pattern of gaps, started from different notes. The last three include the tense intervals on purpose, because that tension gives them their character. Hexatonic blues is the minor pentatonic plus A♭, the "blue note."

## Bass and chords

The low line has four notes, one per bar, and each brings a chord. Moving a note changes the harmony of its whole bar.

- **Choices:** each five-note scale allows eight bass notes, which makes 8⁴ = 4,096 progressions. One of the allowed notes falls outside the melody scale, which makes more chords possible. In minor pentatonic it is B♭, needed for B♭ major and G minor.
- **Blues chords:** D, G, A and B♭ become seventh chords. Some of their notes clash with the scale, such as F♯ in D7 against the melody's F. That clash is typical of blues.
- **Voice leading:** the upper notes of each chord stay near those of the next, so changes sound smooth.
- **Changing scale:** each bass note moves to the nearest one allowed. The original is remembered and comes back when it fits again.
- **Drawn bass:** if one of your lines is set to Bass, the chords follow that line instead of the low line.

Each style has its own progression, which plays while you are in its home scale:

| Style | Home scale | Chords | Roman numerals |
|---|---|---|---|
| Folk | Major | D · G · Bm · A | I – IV – vi – V |
| Orchestra | Minor | Dm · B♭ · F · Am | i – VI – III – v |
| Lo-fi | Major | Gmaj7 · F♯m7 · Bm7 · A9 | IV – iii – vi – V |
| Funk | Minor | Dm7 · Dm7 · G9 · G9 | i – i – IV – IV |
| Rock | Minor | Dm · F · C · G | i – III – VII – IV |
| Synthwave | Minor | Dm · B♭ · F · C | i – VI – III – VII |
| House | Minor | Dm9 · B♭maj7 · Gm7 · Am7 | i – VI – iv – v |
| 8-bit | Major | D · Bm · G · A | I – vi – IV – V |

## Loop lengths

Each line loops at its own length (polymeter). Lines start together again after the least common multiple of their lengths: 6 and 10 beats meet every 30.

With seven lines of 2 to 16 beats, the longest possible wait is:

```math
\text{lcm}(2,5,7,9,11,13,16) = 720{,}720 \text{ beats}
```

At 120 beats per minute, that is about 100 hours. All lengths are whole beats, so lines always share the same pulse.

## Answers

A line adds notes to itself for four bars. The added notes play on a second, labeled strand. The **Drift** lantern has three settings: lines stay still, lines answer themselves, or lines answer and have families.

| Answer | What it plays |
|---|---|
| Harmony above | The tune, two scale steps up |
| Harmony below | The tune, three scale steps down |
| Echo | The tune an octave up, three steps later |
| Notes in between | A note halfway through each long one, pitched between its neighbors |

- **Why two up and three down:** in the first three scales, two steps up is always a major third or perfect fourth, and three steps down is always a perfect fifth or minor sixth. All four are consonant.
- **Low notes:** five scale steps make an octave, so two up and three down reach the same note an octave apart. A low harmony that would fall below the range goes two up instead.
- **Blues:** with six notes, three steps down can land on a tritone. Harmonies are worked out as if the blue note weren't there, and the blue note borrows the harmony of the note below it.
- **Echo timing:** three steps is a dotted eighth note, which falls between beats. The echo effect in the mix uses the same delay.

## Families

With Drift on families, something happens every four bars, in this order:

answer → two or three lines meet → a new line → answer → meet → new line → line solo → band solo → calm

A new line takes something from each parent:

- **Shape** from the first, remixed: upside down, backward, stretched, folded, calmed, or combined with the second parent's shape
- **Rhythm** from the second, sometimes only the first half
- **Sound** from the third, if there is one

To keep families varied, each remix is scored by how far it is from the lines already there. Each shape is sampled at 24 points and scaled to a mean of 0 and a standard deviation of 1. The distance between shapes `p` and `q` is:

```math
D = \sqrt{\frac{1}{24}\sum_{i=1}^{24}(p_i - q_i)^2}
```

The remix farthest from its nearest neighbor usually wins. If every score is below 0.75, a new random curve is used instead.

- **Range:** a new line is placed at the height with the fewest lines around it, so melodies don't crowd each other.
- **Fitting the chord:** on beats 1 and 3, and under long notes, a new line's note moves up to two scale steps to reach a note of the chord. The lines you draw are never changed.
- **Fading:** when there are more than three lines, one fades over four bars. Older lines, and those most like the newcomer, go first. Touching a fading line keeps it.

## Solos

**Line solo.** The newest line plays for four bars in its own sound. Every note comes from a line on screen, with a thread showing which one.

| Bar | Notes |
|---|---|
| 1 | Up to five notes of its own tune |
| 2 | A piece of another line |
| 3 | The notes of bar 1 on the rhythm of bar 2, three scale steps higher |
| 4 | The notes of bar 1 backward, moved up near the top of the range, then the root of the chord |

**Band solo.** The drums, bass and chords that are switched on keep their patterns, and it builds:

| Bar | What is added |
|---|---|
| 1 | The style's hardest drum pattern |
| 2 | Extra bass or chord notes, timed from one of your lines |
| 3 | The same for the other part |
| 4 | Both, and a drum fill |

## Styles and energy

The direction you pull the middle light picks the style. The distance sets the energy, from 0 to 1, which controls:

- **Tempo**, within the style's range. Rock runs from 84 to 158 beats per minute, and House from 112 to 130. The **Speed** lantern, at position `z` from 0 to 1, multiplies this by `2^(1.7(z − 0.5))`, from about 0.55 to 1.8 times.
- **Drums**, by blending a gentle pattern with a hard one. Each digit is how strongly to hit, and faint hits are dropped:

  ```
  Rock kick, gentle   7.......5.5.....
  Rock kick, hard     9..6..8.9.6...8.
  ```

- **Instruments**, in some styles. Rock chords change from clean guitar to distorted power chords. Power chords use only a root, fifth and octave, because distortion makes fuller chords muddy.

Styles also set:

- **Swing:** how late every second step plays. Lo-fi is 30% of a step, and Rock is none.
- **Pumping:** in House, each kick lowers the bass and chords by up to 60%, and they recover before the next.
- **Room:** the amount of reverb. Orchestra has the most, and 8-bit the least.

## Instruments

There are 29 pitched instruments and 19 drum sounds. The main methods:

| Sound | Method |
|---|---|
| Guitar, banjo, harp, electric bass | Karplus–Strong: a short loop of noise, averaged a little on each pass. Pitch is sample rate ÷ loop length |
| Electric piano | FM synthesis: one sine wave shifts the phase of another, and the shift fades |
| Piano | Up to 11 sine waves. Overtone `n` sits at `n × √(1 + 0.0004 n²)`, because stiff strings run slightly sharp |
| Organ | Eight sine waves at Hammond drawbar ratios |
| Bells | Overtones at 1, 2.76, 5.4 and 8.9 times the note, close to those of a metal bar |
| Violin, voices | A sawtooth wave through fixed resonances |
| 8-bit bass | A triangle wave rounded to about 16 levels |
| Synthwave snare | A long noise burst cut off abruptly, like gated reverb |

Each instrument is calculated at every third semitone, then sped up or slowed down by at most one semitone to reach the notes between. That makes 366 sounds, calculated on a separate thread so the picture stays smooth.

## Loudness

Every pitched instrument is matched by its loudest 0.3 seconds, with low frequencies counted less because ears are less sensitive to them.

For a volume position `z` from 0 to 1:

```math
\text{gain} = 0.22 \cdot 10^{1.05z}
```

Equal slider moves are equal changes in decibels, over a 21 dB range.

Each style also has its own level for drums, bass and chords, set by measuring them. The measurements weigh frequencies roughly as ears do, once at full range and once without the lows, as a small speaker would play them.

## Reverb

Reverb is convolution with fading noise. The **Reverb** lantern has three rooms, with noise lasting 2.6, 4.6 or 8 seconds. Dry also turns off the echo and shortens notes to half their length, up to 1.6 steps, so there is silence between them.

## Crossing between songs

Moving to another saved song starts at the next bar line and takes two bars.

- **Lines** from both songs overlap, one set fading out as the other fades in. Notes are stored as scale steps, not pitches, so both songs are always in the same scale.
- **Tempo** moves from `B₁` to `B₂` by equal ratios, where `t` runs from 0 to 1 and `s = t²(3 − 2t)`:

```math
B = B_1 \left(\frac{B_2}{B_1}\right)^{s}
```

- **Scale, bass notes, style and rings** change together at the bar line halfway through.

## Rings

Each ring is one bar of sixteen steps, starting at the top. While playing, a ring turns by an angle θ around an axis in its own plane. For a point `a` along that axis and `b` across it:

```math
(a,\ b,\ 0) \rightarrow (a,\ b\cos\theta,\ b\sin\theta)
```

The last value is depth, `z`. For a figure of size `R`, perspective scales each point by:

```math
\text{scale} = \frac{2.6R}{2.6R - z}
```

Drums turn once every 4 bars, bass every 6 and chords every 8. Rings lie flat when the mouse is near, so the dots can be clicked, and when the device is set to reduce motion.

## Limits

- No scale has more than six notes, so tunes that need all seven notes of a major scale, such as "Happy Birthday," can't be played.
- Everything is centered on D, with no key changes.
- The band always plays in 4/4, though lines can loop at other lengths.

The music maker is a single file with no build step: [`music/index.html`](music/index.html).
