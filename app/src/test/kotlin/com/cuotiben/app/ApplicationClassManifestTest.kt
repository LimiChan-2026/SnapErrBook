package com.cuotiben.app

import android.app.Application
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 回归：Manifest 的 `<application android:name>` 必须指向真实存在的 Application 类。
 *
 * 有意不写 `@Config(application = ...)`，让 Robolectric 按 Manifest 的类名实例化——
 * 2026-12-17 更名时只改了类名和 theme，漏改 Manifest 的 android:name，导致真机启动即
 * ClassNotFoundException 闪退；其余测试都显式指定了 application，拦不住这种漏改。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ApplicationClassManifestTest {

    @Test
    fun manifestApplicationClassIsSnapErrBookApplication() {
        val app = RuntimeEnvironment.getApplication()
        assertTrue(
            "Manifest application class should be ${SnapErrBookApplication::class.java.name}, " +
                "was ${app.javaClass.name}",
            app is SnapErrBookApplication,
        )
    }
}
