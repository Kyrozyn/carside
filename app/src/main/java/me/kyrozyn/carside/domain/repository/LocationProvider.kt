package me.kyrozyn.carside.domain.repository

import kotlinx.coroutines.flow.Flow
import me.kyrozyn.carside.domain.model.GeoLocation

interface LocationProvider {
    val locationUpdates: Flow<GeoLocation?>

    /** Restart / re-request location updates (e.g. after headunit wake from ACC sleep). */
    fun refresh() {}
}
