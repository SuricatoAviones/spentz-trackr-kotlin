package io.github.suricatoaviones.spentztrackr.widget

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.suricatoaviones.spentztrackr.data.widget.WidgetSnapshotStore

/**
 * Único punto de acceso a Hilt desde Glance (docs/12): los receivers no se
 * inyectan; `provideGlance` pide el store por este entry point.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun widgetSnapshotStore(): WidgetSnapshotStore
}
