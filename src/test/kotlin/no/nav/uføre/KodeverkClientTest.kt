package no.nav.uføre

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class KodeverkClientTest {
    @Test
    fun `godtar gjeldende UFO-mappinger fra kodeverket`() {
        val response =
            """{
              "hierarkinivaaer": ["Tema", "TemaSkjemaGjelderverdier"],
              "noder": {
                "UFO": {
                  "kode": "UFO",
                  "termer": {"nb": "Uføretrygd"},
                  "undernoder": {
                    "NAVe 22-06.01": {"kode": "NAVe 22-06.01", "termer": {"nb": "ab0150;"}},
                    "NAV 22-06.01": {"kode": "NAV 22-06.01", "termer": {"nb": "ab0150;"}},
                    "NAV 90-00.08 K": {"kode": "NAV 90-00.08 K", "termer": {"nb": ";ae0058"}},
                    "NAVe 90-00.08 K": {"kode": "NAVe 90-00.08 K", "termer": {"nb": ";ae0058"}}
                  }
                }
              }
            }"""

        assertDoesNotThrow {
            runBlocking {
                validerKodeverk(response)
            }
        }
    }

    @Test
    fun `kaster feil når en ny brevkode finnes under UFO`() {
        val response =
            """{
              "hierarkinivaaer": ["Tema", "TemaSkjemaGjelderverdier"],
              "noder": {
                "UFO": {
                  "kode": "UFO",
                  "termer": {"nb": "Uføretrygd"},
                  "undernoder": {
                    "NAVe 22-06.01": {"kode": "NAVe 22-06.01", "termer": {"nb": "ab0150;"}},
                    "NAV 22-06.01": {"kode": "NAV 22-06.01", "termer": {"nb": "ab0150;"}},
                    "NAV 90-00.08 K": {"kode": "NAV 90-00.08 K", "termer": {"nb": ";ae0058"}},
                    "NAVe 90-00.08 K": {"kode": "NAVe 90-00.08 K", "termer": {"nb": ";ae0058"}},
                    "NAV 22-99.99": {"kode": "NAV 22-99.99", "termer": {"nb": "ab0000;"}}
                  }
                }
              }
            }"""

        assertThrows<KlientFeil> {
            runBlocking {
                validerKodeverk(response)
            }
        }
    }

    @Test
    fun `kaster feil når en eksisterende brevkode får et nytt begrep`() {
        val response =
            """{
              "hierarkinivaaer": ["Tema", "TemaSkjemaGjelderverdier"],
              "noder": {
                "UFO": {
                  "kode": "UFO",
                  "termer": {"nb": "Uføretrygd"},
                  "undernoder": {
                    "NAVe 22-06.01": {"kode": "NAVe 22-06.01", "termer": {"nb": "ab0150;"}},
                    "NAV 22-06.01": {"kode": "NAV 22-06.01", "termer": {"nb": "ab0150;ab9999;"}},
                    "NAV 90-00.08 K": {"kode": "NAV 90-00.08 K", "termer": {"nb": ";ae0058"}},
                    "NAVe 90-00.08 K": {"kode": "NAVe 90-00.08 K", "termer": {"nb": ";ae0058"}}
                  }
                }
              }
            }"""

        assertThrows<KlientFeil> {
            runBlocking {
                validerKodeverk(response)
            }
        }
    }

    @Test
    fun `kaster feil når en eksisterende brevkode mangler`() {
        val response =
            """{
              "hierarkinivaaer": ["Tema", "TemaSkjemaGjelderverdier"],
              "noder": {
                "UFO": {
                  "kode": "UFO",
                  "termer": {"nb": "Uføretrygd"},
                  "undernoder": {
                    "NAV 22-06.01": {"kode": "NAV 22-06.01", "termer": {"nb": "ab0150;"}},
                    "NAV 90-00.08 K": {"kode": "NAV 90-00.08 K", "termer": {"nb": ";ae0058"}},
                    "NAVe 90-00.08 K": {"kode": "NAVe 90-00.08 K", "termer": {"nb": ";ae0058"}}
                  }
                }
              }
            }"""

        assertThrows<KlientFeil> {
            runBlocking {
                validerKodeverk(response)
            }
        }
    }

    @Test
    fun `kaster feil når et forventet begrep mangler`() {
        val response =
            """{
              "hierarkinivaaer": ["Tema", "TemaSkjemaGjelderverdier"],
              "noder": {
                "UFO": {
                  "kode": "UFO",
                  "termer": {"nb": "Uføretrygd"},
                  "undernoder": {
                    "NAVe 22-06.01": {"kode": "NAVe 22-06.01", "termer": {"nb": "ab0150;"}},
                    "NAV 22-06.01": {"kode": "NAV 22-06.01", "termer": {"nb": ";ae0058"}},
                    "NAV 90-00.08 K": {"kode": "NAV 90-00.08 K", "termer": {"nb": ";ae0058"}},
                    "NAVe 90-00.08 K": {"kode": "NAVe 90-00.08 K", "termer": {"nb": ";ae0058"}}
                  }
                }
              }
            }"""

        assertThrows<KlientFeil> {
            runBlocking {
                validerKodeverk(response)
            }
        }
    }

    private suspend fun validerKodeverk(response: String) {
        val tokenClient = mockk<TokenClient>()
        coEvery { tokenClient.hentM2mToken(any()) } returns "test-token"

        val httpClient = HttpClient(
            MockEngine {
                respond(
                    content = response,
                    status = HttpStatusCode.OK,
                    headers = headersOf(
                        HttpHeaders.ContentType,
                        ContentType.Application.Json.toString()
                    )
                )
            }
        )

        try {
            KodeverkClient(httpClient, tokenClient).hentTemaSkjemaGjelder()
        } finally {
            httpClient.close()
        }
    }

}
