pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Noctorium"

/**
 * The shared half of the application, from Noctorium-Base.
 *
 * `core` is everything that does not care what it is running on -- the domain model, the library, the
 * queue, settings, scrobbling, lyrics, the account, Connect -- and it is shared byte for byte with the
 * phone. It lives in its own repository and is included here by path rather than published as an
 * artifact, so an edit to it is a rebuild away instead of a release away.
 *
 * Where it is looked for, in order:
 *
 * 1. NOCTORIUM_BASE, when set: an explicit checkout, for a machine laid out some other way.
 * 2. ../Noctorium-Base: a checkout beside this one. This is the arrangement for working on both at once,
 *    since what is built is whatever is on disk there, with no pointer to move.
 * 3. base/: the submodule this repository carries. This is what a clean clone and the release pipeline
 *    use; `git clone --recursive`, or `git submodule update --init`, brings it in.
 */
val baseCheckout: File = listOfNotNull(
    System.getenv("NOCTORIUM_BASE")?.takeIf { it.isNotBlank() }?.let(::file),
    file("../Noctorium-Base"),
    file("base"),
// A checkout counts only if it has both modules: one from before `jvm` existed would build a desktop with
// half its playback missing, and the next candidate is the better answer.
).firstOrNull { File(it, "core/build.gradle.kts").isFile && File(it, "jvm/build.gradle.kts").isFile }
    ?: error(
        "Noctorium-Base was not found. Either check it out beside this repository as ../Noctorium-Base, " +
            "run `git submodule update --init` to fetch the base/ submodule, or set NOCTORIUM_BASE to a checkout.",
    )

include(":core")
project(":core").projectDir = File(baseCheckout, "core")
// yt-dlp, mpv, Discord and the credential store: everything under the window that the terminal player
// shares. It lived here until Noctorium-cli needed it too.
include(":jvm")
project(":jvm").projectDir = File(baseCheckout, "jvm")
// The web player's server, which the front-ends (Settings › Front end) show.
include(":web")
project(":web").projectDir = File(baseCheckout, "web")
