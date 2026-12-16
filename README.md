# Mistral Glass — prototype 0.2

Native Android app for generating personal HONOR .hnt icon themes. Russian interface. No internet, root, launcher replacement or broad storage permission. Reads launchable apps, renders original icons with configurable alpha and optional adaptive foreground extraction, writes package and activity named PNGs into a nested ZIP. All processing is local.

## Build
JDK 17, Android SDK 35, Gradle 8.9. GitHub Actions builds a debug APK; download the Mistral-Glass-debug artifact.

## Use
Set opacity (85% default). Default color-cut mode removes chromatic pixels (alpha zero above a small chroma threshold), leaving grayscale symbols. Disable color-cut for neutral translucent glass mode that retains colored artwork shapes. Enable foreground extraction if desired. Create .hnt and save into HONOR/Themes in internal storage. Open HONOR Themes → Me → My downloads → Customize → Icons. Apply icons only to keep wallpaper and layout. Choose stock icons to revert. New apps require regenerating and reapplying.

## Limitations
Experimental exporter, not device-tested. The HONOR theme format is based on publicly documented community interoperability findings, not a supported direct-apply API. Firmware can reject an export, render alpha differently, add backgrounds or ignore selected packages/aliases. Legacy icon backgrounds may be baked into artwork; dynamic icons become static; 0% opacity may be rejected or replaced by the launcher. Work/private profiles may not be visible. No guarantee of 100% launcher coverage. Use the export only personally, since icon artwork belongs to respective owners.

References: https://github.com/tzii/magic-themer/blob/main/docs/RESEARCH.md and https://github.com/ToLiveDevelop/Icon-Foundry . Implementation is original.
