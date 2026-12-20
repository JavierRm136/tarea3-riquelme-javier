package cl.ufro.biblioteca.service;

import cl.ufro.biblioteca.dto.ErrorValidacion;
import cl.ufro.biblioteca.dto.ResultadoValidacion;
import cl.ufro.biblioteca.repository.CatalogoLibros;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrestamoValidatorTest {

    private PrestamoValidator validator;

    @BeforeEach
    void setUp() {
        CatalogoLibros catalogoLibros = new CatalogoLibros();
        Clock relojFijo = Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZoneOffset.UTC);
        validator = new PrestamoValidator(catalogoLibros, relojFijo);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("solicitudesValidas")
    @DisplayName("Solicitudes válidas cumplen las 5 reglas")
    void solicitudesValidasSonAceptadas(String descripcion, String cadena) {
        ResultadoValidacion resultado = validator.validar(cadena);

        assertTrue(resultado.valido(), descripcion);
        assertFalse(resultado.errorFormatoCadena());
        assertTrue(resultado.errores().isEmpty());
    }

    private static Stream<Arguments> solicitudesValidas() {
        return Stream.of(
                Arguments.of(
                        "Estudiante con plazo exacto de 7 días",
                        "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17"
                ),
                Arguments.of(
                        "Funcionario con plazo de 10 días y RUT terminado en K",
                        "MAT-0107,10.000.030-K,funcionario,2026-12-01,2026-12-11"
                ),
                Arguments.of(
                        "Docente con plazo de 14 días, fecha igual a hoy y RUT terminado en 0",
                        "HIS-0500,10.000.004-0,docente,2026-12-20,2027-01-03"
                )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cadenasSinCincoCampos")
    @DisplayName("Cadenas sin exactamente 5 campos reportan error de estructura")
    void cadenasSinCincoCamposReportanErrorCadena(String descripcion, String cadena) {
        ResultadoValidacion resultado = validator.validar(cadena);

        assertFalse(resultado.valido(), descripcion);
        assertTrue(resultado.errorFormatoCadena());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("cadena", "La cadena debe contener exactamente 5 campos"),
                resultado.errores().get(0)
        );
    }

    private static Stream<Arguments> cadenasSinCincoCampos() {
        return Stream.of(
                Arguments.of("Menos de 5 campos", "INF-0042,20.345.678-6,estudiante,2026-11-10"),
                Arguments.of("Más de 5 campos", "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17,extra"),
                Arguments.of("Cadena nula", null)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("erroresDeUnSoloCampo")
    @DisplayName("Errores individuales en cada una de las 5 reglas")
    void erroresIndividualesPorRegla(String descripcion, String cadena, String campoEsperado, String mensajeEsperado) {
        ResultadoValidacion resultado = validator.validar(cadena);

        assertFalse(resultado.valido(), descripcion);
        assertFalse(resultado.errorFormatoCadena());
        assertEquals(1, resultado.errores().size());
        assertEquals(new ErrorValidacion(campoEsperado, mensajeEsperado), resultado.errores().get(0));
    }

    private static Stream<Arguments> erroresDeUnSoloCampo() {
        return Stream.of(
                // Regla 1: codigo_libro
                Arguments.of(
                        "Código de libro con formato inválido",
                        "inf-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17",
                        "codigo_libro",
                        "Formato de código no válido"
                ),
                Arguments.of(
                        "Código de libro no encontrado en libros.csv",
                        "INF-9999,20.345.678-6,estudiante,2026-11-10,2026-11-17",
                        "codigo_libro",
                        "Código no encontrado en el catálogo"
                ),
                // Regla 2: rut_usuario
                Arguments.of(
                        "RUT con formato inválido sin puntos",
                        "INF-0042,20345678-6,estudiante,2026-11-10,2026-11-17",
                        "rut_usuario",
                        "Formato de RUT no válido"
                ),
                Arguments.of(
                        "RUT con k minúscula es inválido por formato",
                        "INF-0042,10.000.030-k,estudiante,2026-11-10,2026-11-17",
                        "rut_usuario",
                        "Formato de RUT no válido"
                ),
                Arguments.of(
                        "RUT con dígito verificador incorrecto",
                        "INF-0042,20.345.678-9,estudiante,2026-11-10,2026-11-17",
                        "rut_usuario",
                        "Dígito verificador incorrecto"
                ),
                // Regla 3: tipo_usuario
                Arguments.of(
                        "Tipo de usuario desconocido",
                        "INF-0042,20.345.678-6,invitado,2026-11-10,2026-11-17",
                        "tipo_usuario",
                        "Tipo de usuario no válido"
                ),
                Arguments.of(
                        "Tipo de usuario en mayúsculas no es aceptado",
                        "INF-0042,20.345.678-6,ESTUDIANTE,2026-11-10,2026-11-17",
                        "tipo_usuario",
                        "Tipo de usuario no válido"
                ),
                // Regla 4: fecha_prestamo
                Arguments.of(
                        "Fecha de préstamo inexistente en el calendario",
                        "INF-0042,20.345.678-6,estudiante,2026-02-30,2026-03-05",
                        "fecha_prestamo",
                        "Formato de fecha no válido"
                ),
                Arguments.of(
                        "Fecha de préstamo con formato incorrecto",
                        "INF-0042,20.345.678-6,estudiante,10-11-2026,2026-11-17",
                        "fecha_prestamo",
                        "Formato de fecha no válido"
                ),
                Arguments.of(
                        "Fecha de préstamo posterior a la fecha actual",
                        "INF-0042,20.345.678-6,estudiante,2026-12-21,2026-12-25",
                        "fecha_prestamo",
                        "La fecha de préstamo no puede ser posterior a la fecha actual"
                ),
                // Regla 5: fecha_devolucion
                Arguments.of(
                        "Fecha de devolución inexistente en el calendario",
                        "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-02-30",
                        "fecha_devolucion",
                        "Formato de fecha no válido"
                ),
                Arguments.of(
                        "Fecha de devolución igual a la fecha de préstamo",
                        "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-10",
                        "fecha_devolucion",
                        "La fecha de devolución debe ser posterior a la fecha de préstamo"
                ),
                Arguments.of(
                        "Fecha de devolución anterior a la fecha de préstamo",
                        "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-09",
                        "fecha_devolucion",
                        "La fecha de devolución debe ser posterior a la fecha de préstamo"
                ),
                Arguments.of(
                        "Plazo excedido para estudiante (más de 7 días)",
                        "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-18",
                        "fecha_devolucion",
                        "El plazo excede el máximo permitido para el tipo de usuario"
                ),
                Arguments.of(
                        "Plazo excedido para funcionario (más de 10 días)",
                        "INF-0042,20.345.678-6,funcionario,2026-11-10,2026-11-21",
                        "fecha_devolucion",
                        "El plazo excede el máximo permitido para el tipo de usuario"
                ),
                Arguments.of(
                        "Plazo excedido para docente (más de 14 días)",
                        "INF-0042,20.345.678-6,docente,2026-11-10,2026-11-25",
                        "fecha_devolucion",
                        "El plazo excede el máximo permitido para el tipo de usuario"
                )
        );
    }

    @Test
    @DisplayName("Si tipo_usuario es inválido, en fecha_devolucion solo se valida formato (sin error derivado)")
    void siTipoUsuarioInvalidoSoloValidaFormatoEnFechaDevolucion() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,invalido,2026-11-10,2026-11-01"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals("tipo_usuario", resultado.errores().get(0).campo());
    }

    @Test
    @DisplayName("Si fecha_prestamo es inválida y fecha_devolucion tiene mal formato, sí se reporta error de formato")
    void siFechaPrestamoInvalidaYFechaDevolucionMalFormatoReportaAmbos() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,2026-02-30,fecha-mala"
        );

        assertFalse(resultado.valido());
        assertEquals(2, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("fecha_prestamo", "Formato de fecha no válido"),
                resultado.errores().get(0)
        );
        assertEquals(
                new ErrorValidacion("fecha_devolucion", "Formato de fecha no válido"),
                resultado.errores().get(1)
        );
    }

    @Test
    @DisplayName("Múltiples errores se reportan en el orden de los campos de la cadena")
    void multiplesErroresEnOrden() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-9,estudiante,2026-11-10,2026-11-25"
        );

        assertFalse(resultado.valido());
        assertEquals(2, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("rut_usuario", "Dígito verificador incorrecto"),
                resultado.errores().get(0)
        );
        assertEquals(
                new ErrorValidacion("fecha_devolucion", "El plazo excede el máximo permitido para el tipo de usuario"),
                resultado.errores().get(1)
        );
    }
}
