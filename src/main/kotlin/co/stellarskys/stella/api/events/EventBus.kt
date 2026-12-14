package co.stellarskys.stella.api.events

open class EventBus {
    @PublishedApi internal val subscribers = SubscriberSet()

    inline fun <reified T : Event> on(
        priority: Int = 0,
        register: Boolean = true,
        noinline handler: (T) -> Unit
    ) = EventHandle(T::class.java, handler, priority, this).also {
        subscribers.setup(T::class.java).add(it)
        if (register) it.register()
    }

    fun <T : Event> post(event: T): Boolean {
        @Suppress("UNCHECKED_CAST")
        val handles = subscribers.enabled[event.javaClass] as? Array<EventHandle<T>> ?: return false
        for (h in handles) try { h.handler(event) } catch(e: Exception) { onHandleError(event, e) }
        return event.cancelable && event.cancelled
    }

    open fun onHandleError(event: Event, e: Exception) { e.printStackTrace() }
    @PublishedApi internal fun updateEnabled(eventClass: Class<*>) {
        subscribers.enabled[eventClass] = subscribers.all[eventClass]?.filter { it.registered }?.toTypedArray() ?: return
    }
}