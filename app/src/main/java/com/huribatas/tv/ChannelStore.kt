package com.huribatas.tv

/** Process-wide cache of the channel list so PlayerActivity can look up details. */
object ChannelStore {
    private var channels: List<Channel> = emptyList()
    private var byId: Map<String, Channel> = emptyMap()

    fun set(list: List<Channel>) {
        channels = list
        byId = list.associateBy { it.id }
    }

    fun get(id: String): Channel? = byId[id]
    fun all(): List<Channel> = channels
    fun isEmpty(): Boolean = channels.isEmpty()
}
