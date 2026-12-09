package com.rain.browser.modules.d

import com.rain.browser.core.module.ModuleLifecycleState
import com.rain.browser.core.module.ModuleRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoModuleDTest {
    @Test
    fun moduleDRegistersAndStartsThroughTheExistingRegistry() {
        val module = DemoModuleD()
        val registry = ModuleRegistry(setOf(module))

        assertEquals(ModuleLifecycleState.REGISTERED, registry.get(module.id)?.state)
        assertTrue(registry.start(module.id))
        assertEquals(ModuleLifecycleState.RUNNING, registry.get(module.id)?.state)
        assertEquals("overview", module.entryPoints.single().id)
    }
}
