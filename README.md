# My Store
Personal app store that lists every APK in a public Google Drive folder.

Drive folder naming:
- `Cascade_v1.2.apk`  -> app "Cascade", version 1.2
- `Cascade.png`       -> icon (optional)
- `Cascade.txt`       -> description (optional)

Build: push this folder to GitHub (branch main). Actions builds the APK; download it from the run's Artifacts.
Keep the same `app/store.keystore` for every future build so the store can update itself.
