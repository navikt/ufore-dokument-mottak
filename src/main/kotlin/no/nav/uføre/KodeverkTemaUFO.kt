package no.nav.uføre

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private val logger = KotlinLogging.logger { }

// fra https://kodeverk.ansatt.nav.no/hierarki/TemaSkjemaGjelder
val behandlingstemaUFO = mapOf(
    "NAVe 22-06.01" to "ab0150",
    "NAV 22-06.01" to "ab0150"
)

val behandlingstypeUFO = mapOf(
    "NAV 90-00.08 K" to "ae0058",
    "NAVe 90-00.08 K" to "ae0058"
)

internal fun avgjørBehandlingstema(journalpost: Journalpost): Kode? {
    val behandlingstema = journalpost.behandlingstema
    if (!behandlingstema.isNullOrEmpty()) return Kode(behandlingstema).also { logger.info { "Fant behandlingstema $behandlingstema for journalpost ${journalpost.journalpostId}" } }
    val brevkode = journalpost.dokumenter.firstOrNull()?.brevkode ?: return null
    val behandlingsTemaFraKodeverk = behandlingstemaUFO[brevkode] ?: return null
    logger.info { "Fant behandlingstema $behandlingsTemaFraKodeverk for brevkode $brevkode og journalpost ${journalpost.journalpostId}" }
    return Kode(behandlingsTemaFraKodeverk)
}

internal fun avgjørBehandlingstype(journalpost: Journalpost): Kode? {
    val brevkode = journalpost.dokumenter.firstOrNull()?.brevkode ?: return null
    val behandlingsTypeFraKodeverk = behandlingstypeUFO[brevkode] ?: return null
    logger.info { "Fant behandlingstype $behandlingsTypeFraKodeverk for brevkode $brevkode og journalpost ${journalpost.journalpostId}" }
    return Kode(behandlingsTypeFraKodeverk)
}

internal fun validerKodeverkMotTemaUFO(kodeverk: String) {
    val undernoderFraKodeverk = Json.parseToJsonElement(kodeverk)
        .jsonObject
        .getValue("noder").jsonObject
        .getValue("UFO").jsonObject
        .getValue("undernoder").jsonObject

    logger.info { "Hentet fra kodeverk for tema UFO: $undernoderFraKodeverk" }
    val eksisterendeTermer = behandlingstemaUFO + behandlingstypeUFO

    val muligNyBrevkode = undernoderFraKodeverk.keys.firstOrNull { it !in eksisterendeTermer }
    if (muligNyBrevkode != null) {
        throw KlientFeil("Ny brevkode tilgjengelig i kodeverk: $muligNyBrevkode")
    }

    val termerFraKodeverk = eksisterendeTermer.keys.associateWith { brevkode ->
        val brevkodeNode = undernoderFraKodeverk[brevkode]
            ?: throw KlientFeil("Brevkode mangler i kodeverk: $brevkode")

        brevkodeNode
            .jsonObject.getValue("termer").jsonObject.getValue("nb")
            .jsonPrimitive.content
            .split(';')
            .map(String::trim)
            .filter(String::isNotEmpty)
    }

    for ([brevkode, temaEllerType] in eksisterendeTermer) {
        val muligNyKode = termerFraKodeverk.getValue(brevkode)
        if (muligNyKode != listOf(temaEllerType)) {
            throw KlientFeil("$brevkode: expected only $temaEllerType, found $muligNyKode")
        }
    }
}
