package no.nav.uføre

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*

class KodeverkClient(private val httpClient: HttpClient, private val tokenClient: TokenClient) {

    private val url = System.getenv("KODEVERK_URL") ?: "en lokal URL"

    suspend fun hentTemaSkjemaGjelder(): String {
        val response = httpClient.get("$url/api/v1/hierarki/TemaSkjemaGjelder/noder?spraak=nb") {
            header(HttpHeaders.Authorization, "Bearer ${tokenClient.hentM2mToken(System.getenv("KODEVERK_SCOPE"))}")
            header("Nav-Consumer-Id", "ufore-dokument-mottak")
        }

        if (!response.status.isSuccess()) {
            throw KlientFeil("Kunne ikke hente kodeverk. Status: ${response.status}")
        }

        return response.bodyAsText()
    }
}
