# Custom notification sound

Place your audio file at exactly:

`app/src/main/res/raw/college_notification.mp3`

The filename must be lowercase and use underscores only. The app references it as `R.raw.college_notification`.

The app creates notification channel `college_updates_custom_sound_v1` during the first launch and declares it as Firebase Messaging's default channel. A new channel ID is used because Android does not let apps replace the sound of an existing channel.

If you already installed a build that created this new channel without the MP3 present, uninstall that build (or clear app data) before testing after adding the MP3. Users can also change the channel sound in Android notification settings.

The ZIP contains the Kotlin/manifest changes, but not your personal MP3 file. Copy the MP3 into the path above in the extracted project before building.
