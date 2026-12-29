# Theme tools

Theme packs let Muse change its accent colour, ornaments and launch popup
without shipping a new APK.

## Hosting

Published files live in the public `C1BENK/muse-themes` repository and are
served through jsDelivr:

- Manifest (signed): `https://cdn.jsdelivr.net/gh/C1BENK/muse-themes@main/manifest.json`
- Assets: `https://cdn.jsdelivr.net/gh/C1BENK/muse-themes@main/assets/...`

The app checks the manifest on launch and hourly, caches the last valid
manifest, and falls back to the previous one when offline.

## Key

`node theme-tools/generate-keys.mjs` created:

- `theme-tools/keys/private-key.pem` — secret, gitignored. Back it up; anyone
  with this file can publish themes.
- `theme-tools/keys/public-key.pem` — reference copy. The same public key is
  embedded in `ThemeSignature.kt`.

## Payload schema

See `example-payload.json`. Fields:

- `schema`: must be `1`.
- `version`: bump whenever publishing so the app knows something changed.
- `theme` (nullable):
  - `id`, `name`
  - `accentDark`, `accentLight`: `#RRGGBB` or `#AARRGGBB`. Used for the
    interactive accent (play button, toggles, progress, active tabs). The
    page/artwork backdrop stays driven by the current album cover.
  - `ornaments`: list of overlays. `slot` is one of:
    - `background` — full-screen overlay behind page content
    - `header` — top-centred overlay, height from `aspectRatio` (default 3.2)
    - `cover` — overlay covering the full player cover
    - `url` may be relative to the manifest URL. `opacity` is 0..1.
      `fit` is `fit`, `crop`, `fill` or `inside` (defaults: `crop` for
      background, `fit` otherwise).
  - `effects` (nullable, procedural — no image assets needed):
    - `snowfall` (nullable): falling flakes over the background.
      `flakes` (8..90), `speed` (0.2..3), `opacity` (0.05..1),
      `wind` (-1..1). Values are clamped in the app.
    - `snowPile` (boolean): adds the small interactive snow pile beside the
      Home icon. Tap for a puff, drag it sideways and it springs back.
- `popup` (nullable): centre card shown on launch, at most **once per day
  per device**:
  - `id` (required), `title`, `body`, `imageUrl`
  - `buttonText`, `buttonUrl` (`http`/`https`, opens the browser)
  - `startAt`, `endAt`: optional epoch milliseconds
  - `enabled`: boolean

Published manifests must be signed; unsigned manifests are rejected outside
the in-app draft preview.

## Preview before publishing

1. Write the draft as a plain payload JSON (like `example-payload.json`).
   The Natal draft lives in `theme-tools/drafts/natal/`; its relative
   `assets/natal/...` paths resolve against the manifest URL.
2. Upload the draft folder to the `draft` branch (or any URL), e.g.
   `https://raw.githubusercontent.com/C1BENK/muse-themes/draft/manifest.json`.
   Assets sit alongside it at `draft/assets/natal/...`.
3. In Muse: Settings > App > Appearance > Seasonal theme > Preview or refresh
   theme, paste that URL, and press **Load preview**.
4. Check the live app. **Stop preview** restores the published/cached theme.

Rebuild the Natal draft assets with:

```powershell
python theme-tools/make-natal-assets.py
```

Preview accepts raw unsigned JSON, applies live, and is not saved over the
published theme. The popup is suppressed while previewing.

## Publish

```powershell
node theme-tools/sign-manifest.mjs path\to\payload.json path\to\manifest.json
```

Copy `payload.json` (optional), `manifest.json` and assets into the
`muse-themes` repo (`main` branch), then purge jsDelivr if the manifest was
fetched recently:

```
https://purge.jsdelivr.net/gh/C1BENK/muse-themes@main/manifest.json
```

The app also adds a short cache-busting query when checking on launch.
