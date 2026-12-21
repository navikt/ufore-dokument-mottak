package no.nav.uføre

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val logger = KotlinLogging.logger { }

class OppgaveClient(private val httpClient: HttpClient, private val tokenClient: TokenClient) {
    private val url = System.getenv("OPPGAVE_URL") ?: "en lokal URL"
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun harOppgave(journalpostId: String): Boolean {
        val response: HttpResponse =
            httpClient.get("$url/api/v1/oppgaver/") {
                parameter("statuskategori", "AAPEN")
                parameter("oppgavetype", "JFR")
                parameter("oppgavetype", "FDR")
                parameter("journalpostId", journalpostId)
                header(HttpHeaders.Authorization, "Bearer ${tokenClient.hentM2mToken(System.getenv("OPPGAVE_SCOPE"))}")
            }

        if (response.status != HttpStatusCode.OK) {
            throw KlientFeil("Kunne ikke hente oppgave fra oppgave-api. Status: ${response.status}")
        }

        (val antallTreffTotalt, val oppgaver) = json.decodeFromString<OppgaveResponse>(response.bodyAsText())
        return antallTreffTotalt > 0 && oppgaver.isNotEmpty()
    }

    suspend fun opprettJournalføringsOppgave(journalpost: Journalpost) {
        val request = OpprettOppgaveRequest(
            beskrivelse = journalpost.tittel ?: "Uføretrygd uten tittel",
            kategorisering = Kategorisering(
                tema = Kode("UFO"),
                oppgavetype = Kode("JFR"),
                behandlingstema = avgjørBehandlingstema(journalpost),
                behandlingstype = avgjørBehandlingstype(journalpost)
            ),
            bruker = journalpost.bruker?.let { BrukerTilOppgave(it.id, "PERSON") },
            arkivreferanse = Arkivreferanse(journalpost.journalpostId)
        )

        try {
            opprettOppgave(request)

        } catch (exception: KlientFeil) {
            val kunneIkkeFordeleOppgave = exception.status == HttpStatusCode.UnprocessableEntity
            if (kunneIkkeFordeleOppgave) {
                opprettFordelingsOppgave(journalpost)
            } else {
                throw exception
            }
        }
    }

    suspend fun opprettFordelingsOppgave(journalpost: Journalpost) {
        val request = OpprettOppgaveRequest(
            kategorisering = Kategorisering(
                tema = Kode("UFO"),
                oppgavetype = Kode("FDR"),
                behandlingstema = null,
                behandlingstype = null
            ),
            arkivreferanse = Arkivreferanse(journalpost.journalpostId)
        )
        opprettOppgave(request)
    }

    private suspend fun opprettOppgave(request: OpprettOppgaveRequest) {
        val response = httpClient.post("$url/api/v2/oppgaver/") {
            header(HttpHeaders.Authorization, "Bearer ${tokenClient.hentM2mToken(System.getenv("OPPGAVE_SCOPE"))}")
            setBody(json.encodeToString(request))
        }

        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            logger.error { "Kunne ikke opprette oppgave. Oppgavetype: ${request.kategorisering.oppgavetype}. Respons: $body" }
            throw KlientFeil("Kunne ikke opprette oppgave. Status: ${response.status}", response.status)
        }

        logger.info(teamLogsMarker) { "Opprettet oppgave: $body" }
    }
}

@Serializable
data class OpprettOppgaveRequest(
    val beskrivelse: String? = null,
    val kategorisering: Kategorisering,
    val nøkkelord: List<String>? = null,
    val bruker: BrukerTilOppgave? = null,
    val arkivreferanse: Arkivreferanse,
)

@Serializable
data class Kategorisering(
    val tema: Kode,
    val oppgavetype: Kode,
    val behandlingstema: Kode?,
    val behandlingstype: Kode?,
)

@Serializable
data class Kode(
    val kode: String,
)

@Serializable
data class BrukerTilOppgave(
    val ident: String,
    val type: String,
)

@Serializable
data class Arkivreferanse(
    val journalpostId: String,
)

@Serializable
data class OppgaveResponse(
    val antallTreffTotalt: Int,
    val oppgaver: List<Oppgave>
)

@Serializable
data class Oppgave(val id: Long)
