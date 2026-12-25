"""ELORAFOX: what EloraFox leaves out so that it needs less memory and space.

The emoji font: IronFox puts Google's 10 MB emoji font in the app, and all of it stays in memory from start to end.
It only served the app's own texts, such as page titles: websites use the phone's emoji, and from Android 15 on it was
never used at all. Without it the app's texts use the phone's emoji too.
"""
from paths import FENIX

EDITS = {
    # Leftovers of the build that Firefox puts in the app: they name the folders of the computer that built it
    "android-components/components/feature/webcompat/build.gradle": [
        ('"**/data/interventions", "**/templates"\n',
         '"**/data/interventions", "**/templates",\n'
         '                "**/.deps/**", "**/__pycache__/**", "**/runtests.py"\n'),
    ],
    "fenix/app/build.gradle": [
        ("""    implementation libs.androidx.emoji2.bundled
""", ""),
    ],
    FENIX + "FenixApplication.kt": [
        ("""import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat
""", ""),
        ("""        applicationScope.launch {
            initializeEmojiCompat()
        }

""", ""),
        ("""
    /**
     * Initializes EmojiCompat manually on a background thread.
     *
     * By initializing manually, we avoid the startup penalty associated with the default EmojiCompat initializer's
     * ContentProvider. [DefaultEmojiCompatConfig] is used to automatically find a compatible font provider (such as
     * Google Play Services).
     *
     * @param dispatcher The [CoroutineDispatcher] on which the initialization will occur. Defaults to [ioDispatcher].
     */
    private suspend fun initializeEmojiCompat(dispatcher: CoroutineDispatcher = ioDispatcher) {
        if (SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) return

        if (true) {
            // If the device has no compatible provider (e.g. no Play Services), config will be null.
            val config = BundledEmojiCompatConfig(applicationContext, ContextCompat.getMainExecutor(applicationContext))

            config.setReplaceAll(true)

            config.registerInitCallback(
                object : EmojiCompat.InitCallback() {
                    override fun onInitialized() {
                        Log.log(
                            tag = "EmojiCompat",
                            message = "EmojiCompat initialization completed",
                        )
                    }

                    override fun onFailed(throwable: Throwable?) {
                        Log.log(
                            tag = "EmojiCompat",
                            throwable = throwable,
                            message = "EmojiCompat initialization failed",
                        )
                    }
                }
            )

            EmojiCompat.init(config)
        }
    }
""", ""),
    ],
}
