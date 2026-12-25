# FactFlow Web Studio

A separate, browser-based, local-first image-to-video editing workspace. The existing Android project is unchanged.

## Open it

After GitHub Pages is enabled and the deployment workflow succeeds:

`https://abhish1yadav01-del.github.io/FactFlow-AI/web-studio/`

You can also run it locally by opening `index.html` in a modern browser.

## Current preview features

- Import multiple still images, narration audio and optional background music.
- Preview a vertical 9:16 composition.
- Reorder images and edit each image's duration, zoom, horizontal/vertical framing and transition.
- Distribute the narration duration evenly across images as a starting point.
- Export a local WebM video using the browser's MediaRecorder API.
- Expose a restricted `window.factflowControl` action API and a JSON command console.
- No paid API key, cloud rendering service, account, or media upload is required.

## Important limitations

- This is an early functional preview, not a finished professional editor.
- Even distribution is not word-level or semantic narration synchronization.
- There is no automatic Hindi/Hinglish transcription, scene understanding, subtitle generation, or automatic image-to-sentence matching yet.
- The first export format is WebM, not MP4. Browser/device support and available memory affect export reliability.
- The project JSON currently stores edit settings but does not embed imported media. Re-import the media after reopening.
- The JSON action console is a local control bridge. Gemini Live screen sharing does **not** automatically call it. A supported Gemini integration or a user-mediated command handoff is required for direct AI operation. Do not assume unlimited free Gemini automation.
- The background-music mix is a basic preview implementation; verify the exported result before publishing.

## Privacy and cost

Media is handled in the browser and is not uploaded by this app. No paid AI API is called. Local processing still uses device CPU, memory, storage and battery.

## Deploy

The repository workflow at `.github/workflows/deploy-web-studio.yml` deploys this folder to GitHub Pages. In the repository settings, set **Pages → Build and deployment → Source → GitHub Actions** if Pages is not already enabled.
