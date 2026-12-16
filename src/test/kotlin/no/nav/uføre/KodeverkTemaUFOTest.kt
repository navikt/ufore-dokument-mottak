package no.nav.uføre

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class KodeverkTemaUFOTest {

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
            validerKodeverkMotTemaUFO(response)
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
            validerKodeverkMotTemaUFO(response)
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
            validerKodeverkMotTemaUFO(response)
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
            validerKodeverkMotTemaUFO(response)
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
            validerKodeverkMotTemaUFO(response)
        }
    }
}
