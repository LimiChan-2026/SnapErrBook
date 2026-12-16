package com.cuotiben.app

import android.os.Looper
import android.view.ViewGroup
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * L3 冒烟：真实 Application + MainActivity 启动与首帧组合，不替代真机 L4。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SnapErrBookApplication::class)
class AppStartupTest {

    @Test
    fun applicationBuildsContainer() {
        val app = RuntimeEnvironment.getApplication() as SnapErrBookApplication
        assertNotNull(app.container)
    }

    @Test
    fun mainActivityStartsAndComposesWithoutCrash() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse("activity finishing", activity.isFinishing)
        val content = activity.findViewById<ViewGroup>(android.R.id.content)
        assertTrue("content should have child views", content.childCount > 0)

        controller.pause().stop().destroy()
    }
}
