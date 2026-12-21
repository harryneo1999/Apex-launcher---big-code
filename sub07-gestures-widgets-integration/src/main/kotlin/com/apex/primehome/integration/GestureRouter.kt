package com.apex.primehome.integration

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

fun interface GestureActionHandler {
    fun execute(action: GestureAction): Boolean
}

class GestureRouter(
    initialBindings: Map<GestureTrigger, GestureBinding> = defaultBindings(),
    private val store: GestureBindingStore? = null
) {
    private val _bindings = MutableStateFlow(
        store?.loadBindings()?.takeIf { it.isNotEmpty() } ?: initialBindings
    )
    val bindings: StateFlow<Map<GestureTrigger, GestureBinding>> = _bindings.asStateFlow()

    fun setBinding(binding: GestureBinding) {
        _bindings.value = _bindings.value + (binding.trigger to binding)
        store?.saveBindings(_bindings.value)
    }

    fun removeBinding(trigger: GestureTrigger) {
        _bindings.value = _bindings.value - trigger
        store?.saveBindings(_bindings.value)
    }

    fun replaceAll(bindings: Map<GestureTrigger, GestureBinding>) {
        _bindings.value = bindings
        store?.saveBindings(_bindings.value)
    }

    fun resolve(trigger: GestureTrigger): GestureAction {
        val binding = _bindings.value[trigger] ?: return GestureAction.None
        return if (binding.enabled) binding.action else GestureAction.None
    }

    fun dispatch(trigger: GestureTrigger, handler: GestureActionHandler): Boolean {
        val action = resolve(trigger)
        if (action is GestureAction.None) return false
        return runCatching { handler.execute(action) }.getOrDefault(false)
    }

    companion object {
        fun defaultBindings(): Map<GestureTrigger, GestureBinding> = mapOf(
            GestureTrigger.SWIPE_UP to GestureBinding(GestureTrigger.SWIPE_UP, GestureAction.OpenDrawer),
            GestureTrigger.SWIPE_DOWN to GestureBinding(GestureTrigger.SWIPE_DOWN, GestureAction.ExpandNotifications),
            GestureTrigger.DOUBLE_TAP to GestureBinding(GestureTrigger.DOUBLE_TAP, GestureAction.LockScreen),
            GestureTrigger.DOCK_SWIPE_UP to GestureBinding(GestureTrigger.DOCK_SWIPE_UP, GestureAction.OpenSearch)
        )
    }
}
