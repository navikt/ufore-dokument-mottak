package no.nav.uføre

import io.github.oshai.kotlinlogging.Marker

val erDev = System.getenv("NAIS_CLUSTER_NAME") == "dev-gcp"

val teamLogsMarker = object : Marker {
    override fun getName() = "TEAM_LOGS"
}
