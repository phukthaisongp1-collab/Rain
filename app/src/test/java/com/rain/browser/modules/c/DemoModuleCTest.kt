package com.rain.browser.modules.c

import com.rain.browser.core.module.ModuleLifecycleState
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.modules.demo.DemoModuleA
import com.rain.browser.modules.demo.DemoModuleB
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoModuleCTest {
    @Test
    fun moduleCStartupFailureDoesNotStopModulesAAndB() {
        val moduleA = DemoModuleA()
        val moduleB = DemoModuleB()
        val moduleC = DemoModuleC()
        val registry = ModuleRegistry(setOf(moduleA, moduleB, moduleC))

        assertFalse(registry.start(moduleC.id))
        assertEquals(ModuleLifecycleState.FAILED, registry.get(moduleC.id)?.state)

        assertTrue(registry.start(moduleA.id))
        assertTrue(registry.start(moduleB.id))
        assertEquals(ModuleLifecycleState.RUNNING, registry.get(moduleA.id)?.state)
        assertEquals(ModuleLifecycleState.RUNNING, registry.get(moduleB.id)?.state)
    }
}
