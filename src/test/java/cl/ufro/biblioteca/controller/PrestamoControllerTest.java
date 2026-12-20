package cl.ufro.biblioteca.controller;

import cl.ufro.biblioteca.repository.CatalogoLibros;
import cl.ufro.biblioteca.service.PrestamoValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PrestamoControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        CatalogoLibros catalogoLibros = new CatalogoLibros();
        Clock relojFijo = Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZoneOffset.UTC);
        PrestamoValidator validator = new PrestamoValidator(catalogoLibros, relojFijo);
        PrestamoController controller = new PrestamoController(validator);
        this.mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("POST /api/prestamos/validar con solicitud válida retorna HTTP 200")
    void validarSolicitudValidaRetornaHttp200() throws Exception {
        String body = """
                { "cadena": "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17" }
                """;

        mockMvc.perform(post("/api/prestamos/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true))
                .andExpect(jsonPath("$.mensaje").value("Préstamo validado correctamente"))
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.errores").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/prestamos/validar con errores en campos retorna HTTP 200 con lista ordenada")
    void validarSolicitudInvalidaRetornaHttp200ConErroresOrdenados() throws Exception {
        String body = """
                { "cadena": "INF-0042,20.345.678-9,estudiante,2026-11-10,2026-11-25" }
                """;

        mockMvc.perform(post("/api/prestamos/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.errores.length()").value(2))
                .andExpect(jsonPath("$.errores[0].campo").value("rut_usuario"))
                .andExpect(jsonPath("$.errores[0].mensaje").value("Dígito verificador incorrecto"))
                .andExpect(jsonPath("$.errores[1].campo").value("fecha_devolucion"))
                .andExpect(jsonPath("$.errores[1].mensaje").value("El plazo excede el máximo permitido para el tipo de usuario"))
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.mensaje").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/prestamos/validar sin exactamente 5 campos retorna HTTP 400")
    void validarCadenaSinCincoCamposRetornaHttp400() throws Exception {
        String body = """
                { "cadena": "INF-0042,20.345.678-6,estudiante,2026-11-10" }
                """;

        mockMvc.perform(post("/api/prestamos/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.errores.length()").value(1))
                .andExpect(jsonPath("$.errores[0].campo").value("cadena"))
                .andExpect(jsonPath("$.errores[0].mensaje").value("La cadena debe contener exactamente 5 campos"))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    @Test
    @DisplayName("POST /api/prestamos/validar con cuerpo sin cadena retorna HTTP 400")
    void validarCuerpoSinCadenaRetornaHttp400() throws Exception {
        mockMvc.perform(post("/api/prestamos/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.errores[0].campo").value("cadena"))
                .andExpect(jsonPath("$.errores[0].mensaje").value("La cadena debe contener exactamente 5 campos"));
    }
}
