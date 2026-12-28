# Shader Elsio

A fork of [Shader Editor](https://github.com/markusfisch/ShaderEditor) by
Markus Fisch, changed so that single-pass
[Shadertoy](https://www.shadertoy.com/) "Image" shaders can be pasted in
**exactly as they are** — no manual editing of headers or uniforms — and
run on an Android phone or tablet, including as a live wallpaper.

Create and edit [GLSL](https://en.wikipedia.org/wiki/GLSL) shaders on your
Android device and use them as live wallpaper, just like the original app.

## Download

Get the APK from the [Releases](../../releases) page of this fork.

The APK is a debug build signed with a fixed key, meant for direct
installation (sideloading). Android may warn you about installing an app
from outside a store; that warning is expected for an APK distributed this
way. The app installs **side by side** with the original Shader Editor —
it uses a different application ID (`...shadereditor.elsio`) and the name
**Shader Elsio** — so it does not replace or disturb the original.

Requires Android 6.0 (API 23) or newer. Adapted Shadertoy shaders are
compiled as GLSL ES 3.00, so they need a device with OpenGL ES 3.0.

## Screenshots

<img
	src="fastlane/metadata/android/en-US/images/phoneScreenshots/screencap-main.png"
	alt="Screenshot" width="160"/>
<img
	src="fastlane/metadata/android/en-US/images/phoneScreenshots/screencap-keyboard.png"
	alt="Screenshot with soft keyboard" width="160"/>

## Tested with real Shadertoy shaders

These are well-known Shadertoy shaders — some of them former Shader of
the Week picks — that were tested one by one in this fork, pasted in
exactly as published. What they have in common: none of them uses
buffers, so all of them run as single-pass "Image" shaders.

| [![Jump Metal](docs/images/tested-shaders/01-jump-metal-elsio.jpg)](https://www.shadertoy.com/view/lXjfDm) | [![Cave Diving](docs/images/tested-shaders/02-cave-diving-elsio.jpg)](https://www.shadertoy.com/view/XcVyWD) | [![Polyhedral Gears](docs/images/tested-shaders/03-polyhedral-gears-shane.jpg)](https://www.shadertoy.com/view/lt3cz7) |
| :---: | :---: | :---: |
| [Jump Metal](https://www.shadertoy.com/view/lXjfDm) by @elsio | [Cave Diving](https://www.shadertoy.com/view/XcVyWD) by @elsio | [Polyhedral Gears](https://www.shadertoy.com/view/lt3cz7) by @shane |

| [![Building Toys](docs/images/tested-shaders/04-building-toys-elsio.jpg)](https://www.shadertoy.com/view/DstBR2) | [![Biomine](docs/images/tested-shaders/05-biomine-shane.jpg)](https://www.shadertoy.com/view/4lyGzR) | [![Mandelbrot Pattern Decoration](docs/images/tested-shaders/06-mandelbrot-pattern-decoration-shane.jpg)](https://www.shadertoy.com/view/ttscWn) |
| :---: | :---: | :---: |
| [Building Toys](https://www.shadertoy.com/view/DstBR2) by @elsio | [Biomine](https://www.shadertoy.com/view/4lyGzR) by @shane | [Mandelbrot Pattern Decoration](https://www.shadertoy.com/view/ttscWn) by @shane |

The phone images above are illustrative mockups generated with Nano
Banana from these shaders, not screenshots. The shaders themselves were
each run and checked on a real phone; click any image to open the
original on Shadertoy, copy its code and paste it into the app.

## What this fork changes

Upstream Shader Editor already knew about Shadertoy code, but it handled
it by **rewriting what you pasted**: renaming `iTime` to `time`,
`iResolution` to `resolution` and so on, and inserting its own header and
`main()` into your text. That works, but the code in the editor is no
longer the code from Shadertoy, and copying it back and forth means
undoing the translation every time.

This fork takes the opposite approach: **your code is never rewritten.**
The adaptation happens only at compile time, behind the scenes.

* **Paste Shadertoy code unchanged.** The upstream paste-time conversion
  is disabled, so what you paste is what stays in the editor, character
  for character.
* **A runtime adapter** (`ShadertoyAdapter.java`, new in this fork)
  detects Shadertoy-style code — a `mainImage()` function and no
  `main()` — ignoring comments, preprocessor directives and struct
  definitions while looking. Native Shader Editor shaders that define
  their own `main()` are left completely untouched.
* **The adapter supplies what the Shadertoy website supplies.** At
  compile time it wraps your code with a generated header and footer:
  `#version 300 es`, high precision, the app's own uniforms
  (`resolution`, `time`, `frame`, `mouse`, `date`), and `#define`s that
  map the Shadertoy names onto them:

  | Shadertoy name | Mapped to |
  | --- | --- |
  | `iResolution` | `vec3(resolution, 1.0)` |
  | `iTime` | `time` |
  | `iFrame` | `frame` |
  | `iMouse` | `mouse` |
  | `iDate` | `date` |
  | `iTimeDelta` | `1.0 / 60.0` (fixed) |
  | `iFrameRate` | `60.0` (fixed) |

  `iChannel0`–`iChannel3` are also declared (see limitations below), and
  a generated `main()` calls your `mainImage()` with `gl_FragCoord.xy`
  and forces the output alpha to `1.0`, like Shadertoy does.
* **Name collisions are avoided.** If your shader uses its own variables
  called `resolution`, `time`, `frame`, `mouse` or `date`, they are
  renamed internally (with an `st_` prefix) so they cannot clash with
  the app's uniforms. Your text in the editor still shows your names.
* **Uninitialized variables start at zero.** WebGL zeroes local
  variables; many phone GPUs do not, so a shader that works on Shadertoy
  can show garbage on a phone. The adapter zero-initializes uninitialized
  local variables of scalar, vector and matrix types before compiling,
  matching the behaviour Shadertoy authors are used to.
* **Error lines still point at your code.** The number of generated
  header lines is fed into the app's line mapping, so compiler errors
  are reported against the line numbers you see in the editor, not
  against the hidden wrapped source.
* **No LeakCanary.** The debug-only LeakCanary dependency was removed,
  so this build does not install the extra "Leaks" launcher icon that
  upstream debug builds show.
* **Its own identity and build.** The debug version is suffixed
  `-elsio.3` (based on upstream 2.37.0), and a GitHub Actions workflow
  (`.github/workflows/elsio.yml`) builds the APK with a fixed signing
  key, renames the app to **Shader Elsio** and gives it the `.elsio`
  application ID suffix, so it installs next to the original.

Everything else is upstream Shader Editor, unchanged: live preview,
syntax and error highlighting, live wallpaper, sensor/camera/battery
uniforms, multiple touches, render resolutions, backbuffer texture,
imported textures and cube maps. See [FAQ.md](FAQ.md) for the original
app's frequently asked questions.

## Limitations

This fork targets **single-pass "Image" shaders** — the kind with only a
`mainImage()` and no buffers. In particular:

* **No multipass yet.** Buffer A–D, the Common tab and Sound shaders are
  not supported in this version. A shader that needs a previous pass
  will not work as-is — but see the roadmap below.
* **Channel textures are not assignable yet.** `iChannel0`–`iChannel3`
  are declared so that code referencing them compiles, but there is no
  way to attach a texture to them the way Shadertoy does, so shaders
  that actually read texture content from a channel will not look right.
  `iChannelResolution`, `iChannelTime` and `iSampleRate` are not
  provided.
* **`iTimeDelta` and `iFrameRate` are fixed** at 1/60 s and 60 fps; they
  are not measured from the real frame rate.
* **Paste plain Shadertoy code.** If a shader already carries its own
  `#version` line or its own declarations of `iResolution`, `iTime`,
  etc., those will collide with the generated header. Remove such a
  header before pasting — the adapter adds it for you.
* The adapter is a heuristic, not a full GLSL parser. Unusual code
  shapes (for example, uninitialized arrays or struct-typed locals) may
  not be zero-initialized, and a user variable literally named
  `st_color` would collide with the generated output variable.

## Roadmap

Multipass support — Shadertoy's Buffer A–D passes, with the Common tab
shared between them — is planned, but not implemented yet. That work is
also what will let `iChannel0`–`iChannel3` point at real textures and at
previous buffer results, the way they do on Shadertoy. No timeline is
promised; this is a personal fork, developed and tested on one phone.

## Building

```sh
./gradlew assembleDebug
```

A local build produces the debug variant (`...shadereditor.debug`,
version `2.37.0-elsio.3`). The published APK is built by the
`elsio.yml` GitHub Actions workflow, which additionally renames the app
to Shader Elsio, switches the application ID suffix to `.elsio` and signs
with a fixed key supplied through the `KEYSTORE_B64` repository secret —
so that workflow only works in a repository where that secret is set.

## Credits and license

Shader Editor is the work of
[Markus Fisch](https://github.com/markusfisch/ShaderEditor). If you find
the app useful, please support the original author — for example via
[buy me a coffee](https://www.buymeacoffee.com/markusfisch) or
[Liberapay](https://liberapay.com/markusfisch/) — and get the original
from [F-Droid](https://f-droid.org/en/packages/de.markusfisch.android.shadereditor/)
or [Google Play](https://play.google.com/store/apps/details?id=de.markusfisch.android.shadereditor).

The Shadertoy adaptation in this fork was made by Elsio Antunes working
with Claude (Anthropic's AI assistant): Elsio defined the goal — Shadertoy
code running without hand-editing headers and uniforms — and tested the
result on his phone; Claude wrote the adapter code.

Licensed under the [MIT License](LICENSE), same as upstream.
