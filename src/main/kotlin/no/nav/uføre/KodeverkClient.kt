package no.nav.uføre

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private val logger = KotlinLogging.logger { }

class KodeverkClient(private val httpClient: HttpClient, private val tokenClient: TokenClient) {

    private val url = System.getenv("KODEVERK_URL") ?: "en lokal URL"

    suspend fun hentTemaSkjemaGjelder() {
        val response = httpClient.get("$url/api/v1/hierarki/TemaSkjemaGjelder/noder?spraak=nb") {
            header(HttpHeaders.Authorization, "Bearer ${tokenClient.hentM2mToken(System.getenv("KODEVERK_SCOPE"))}")
            header("Nav-Consumer-Id", "ufore-dokument-mottak")
        }

        if (!response.status.isSuccess()) {
            throw KlientFeil("Kunne ikke hente kodeverk. Status: ${response.status}")
        }

        val undernoderFraKodeverk = Json.parseToJsonElement(response.bodyAsText())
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
}
