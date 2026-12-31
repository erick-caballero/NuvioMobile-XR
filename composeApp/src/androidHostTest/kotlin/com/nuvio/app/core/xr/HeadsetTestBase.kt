package com.nuvio.app.core.xr

import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.xr.compose.platform.LocalSession
import androidx.xr.runtime.Session
import androidx.xr.runtime.math.Pose
import androidx.xr.runtime.math.Ray
import androidx.xr.runtime.math.Vector3
import androidx.xr.scenecore.ActivitySpace
import androidx.xr.scenecore.Entity
import androidx.xr.scenecore.MovableComponent
import androidx.xr.scenecore.PanelEntity
import androidx.xr.scenecore.SpatialCapability
import androidx.xr.scenecore.SurfaceEntity
import androidx.xr.scenecore.scene
import androidx.xr.scenecore.testing.MovableComponentTester
import androidx.xr.scenecore.testing.SceneCoreTestRule
import com.nuvio.app.core.ui.NuvioTheme
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** Runs the app on the fake headset of the Jetpack XR SDK: real layout and entities, but nothing is drawn. */
abstract class HeadsetTestBase {
    @get:Rule(order = 0)
    val headset = object : ExternalResource() {
        override fun before() {
            val packages: PackageManager = RuntimeEnvironment.getApplication().packageManager
            shadowOf(packages).setSystemFeature("android.software.xr.api.spatial", true)
        }
    }

    @get:Rule(order = 1)
    val sceneRule = SceneCoreTestRule()

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<ComponentActivity>()

    protected lateinit var session: Session

    protected fun showOnHeadset(content: @Composable () -> Unit) {
        compose.setContent {
            LocalSession.current?.let { session = it }
            NuvioTheme { ProvideXrEnvironment { content() } }
        }
        compose.waitForIdle()
    }

    protected fun enterFullSpace() = setCapabilities(ALL_CAPABILITIES)

    protected fun enterHomeSpace() = setCapabilities(emptySet())

    private fun setCapabilities(capabilities: Set<SpatialCapability>) {
        compose.runOnIdle { sceneRule.sceneTester.spatialCapabilities = capabilities }
        compose.waitForIdle()
    }

    /** Compose sends these from a handler that belongs to the first test of the process, and is gone in later ones. */
    protected fun applyStateChanges() {
        compose.runOnIdle { Snapshot.sendApplyNotifications() }
        compose.waitForIdle()
    }

    /**
     * Runs the interface for a moment and tells whether it came to rest. Unlike `waitForIdle` this also returns when
     * something keeps animating, or when a crash stopped the interface. The clock only moves by hand afterwards.
     */
    protected fun settles(): Boolean {
        compose.mainClock.autoAdvance = false
        repeat(40) {
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeByFrame()
            shadowOf(Looper.getMainLooper()).idle()
        }
        return Recomposer.runningRecomposers.value.none { it.hasPendingWork }
    }

    protected val mainPanel: PanelEntity get() = session.scene.mainPanelEntity

    protected fun videoScreens(): List<SurfaceEntity> = session.scene.getEntitiesOfType(SurfaceEntity::class.java).filter { it.parent != null }

    protected fun videoScreen(): SurfaceEntity = videoScreens().last()

    /** The fake headset doesn't pass the scale of an entity on to what is in it. */
    protected fun Entity.placeInRoom(): Pose = ancestors().fold(Pose.Identity) { inner, entity ->
        val outer = entity.getPose()
        Pose(
            outer.translation + outer.rotation * (inner.translation * entity.getScale()),
            outer.rotation * inner.rotation,
        )
    }

    protected fun Entity.scaleInRoom(): Float = ancestors().fold(1f) { scale, entity -> scale * entity.getScale() }

    /** From the inside out. */
    private fun Entity.ancestors(): Sequence<Entity> = generateSequence(this) { it.parent }.takeWhile { it !is ActivitySpace }

    /** Drags like the system does: the entity itself moves, and the app is told about it. */
    protected fun drag(entity: Entity, to: Pose, scale: Float = 1f) {
        compose.runOnIdle {
            val tester = sceneRule.createTester<MovableComponentTester>(
                entity.getComponentsOfType(MovableComponent::class.java).single(),
            )
            val ray = Ray(Vector3.Zero, Vector3.Forward)
            val scales = Vector3(scale, scale, scale)
            tester.triggerOnMoveStart(ray, entity.getPose(), Vector3.One, checkNotNull(entity.parent))
            tester.triggerOnMoveUpdate(ray, to, scales)
            entity.setPose(to)
            tester.triggerOnMoveEnd(ray, to, scales)
        }
        applyStateChanges()
    }

    private companion object {
        val ALL_CAPABILITIES = setOf(
            SpatialCapability.SPATIAL_UI,
            SpatialCapability.SPATIAL_3D_CONTENT,
            SpatialCapability.SPATIAL_AUDIO,
            SpatialCapability.PASSTHROUGH_CONTROL,
            SpatialCapability.APP_ENVIRONMENT,
            SpatialCapability.EMBED_ACTIVITY,
        )
    }
}
