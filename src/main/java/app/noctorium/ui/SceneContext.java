package app.noctorium.ui;

import androidx.compose.runtime.ProvidableCompositionLocal;
import androidx.compose.ui.scene.ComposeSceneContext;
import androidx.compose.ui.scene.ComposeSceneContext_skikoKt;

/** Where Compose makes its menus and dialogs, which it keeps from Kotlin but not from Java. Used by WatchLayers alone. */
final class SceneContext {
    private SceneContext() {}

    static final ProvidableCompositionLocal<ComposeSceneContext> LOCAL = ComposeSceneContext_skikoKt.getLocalComposeSceneContext();
}