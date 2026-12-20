package cl.ufro.biblioteca.service;

import cl.ufro.biblioteca.dto.ErrorValidacion;
import cl.ufro.biblioteca.dto.ResultadoValidacion;
import cl.ufro.biblioteca.repository.CatalogoLibros;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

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

    // --- Solicitudes válidas ---

    @Test
    @DisplayName("Solicitud válida para estudiante con plazo exacto de 7 días")
    void solicitudValidaEstudiantePlazoMaximo() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17"
        );

        assertTrue(resultado.valido());
        assertFalse(resultado.errorFormatoCadena());
        assertTrue(resultado.errores().isEmpty());
    }

    @Test
    @DisplayName("Solicitud válida para funcionario con plazo de 10 días y RUT terminado en K")
    void solicitudValidaFuncionarioRutConK() {
        ResultadoValidacion resultado = validator.validar(
                "MAT-0107,10.000.030-K,funcionario,2026-12-01,2026-12-11"
        );

        assertTrue(resultado.valido());
        assertTrue(resultado.errores().isEmpty());
    }

    @Test
    @DisplayName("Solicitud válida para docente con plazo de 14 días, fecha de préstamo igual a hoy y RUT terminado en 0")
    void solicitudValidaDocenteFechaHoyRutConCero() {
        ResultadoValidacion resultado = validator.validar(
                "HIS-0500,10.000.004-0,docente,2026-12-20,2027-01-03"
        );

        assertTrue(resultado.valido());
        assertTrue(resultado.errores().isEmpty());
    }

    // --- Validación de estructura de cadena (5 campos) ---

    @Test
    @DisplayName("Cadena con menos de 5 campos reporta error de cadena")
    void cadenaConMenosDeCincoCampos() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,2026-11-10"
        );

        assertFalse(resultado.valido());
        assertTrue(resultado.errorFormatoCadena());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("cadena", "La cadena debe contener exactamente 5 campos"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Cadena con más de 5 campos reporta error de cadena")
    void cadenaConMasDeCincoCampos() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17,extra"
        );

        assertFalse(resultado.valido());
        assertTrue(resultado.errorFormatoCadena());
        assertEquals(
                new ErrorValidacion("cadena", "La cadena debe contener exactamente 5 campos"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Cadena nula reporta error de cadena")
    void cadenaNula() {
        ResultadoValidacion resultado = validator.validar(null);

        assertFalse(resultado.valido());
        assertTrue(resultado.errorFormatoCadena());
        assertEquals(
                new ErrorValidacion("cadena", "La cadena debe contener exactamente 5 campos"),
                resultado.errores().get(0)
        );
    }

    // --- Regla 1: codigo_libro ---

    @Test
    @DisplayName("Regla 1: código de libro con formato inválido")
    void codigoLibroFormatoInvalido() {
        ResultadoValidacion resultado = validator.validar(
                "inf-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("codigo_libro", "Formato de código no válido"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 1: código de libro con formato válido pero inexistente en libros.csv")
    void codigoLibroNoEncontradoEnCatalogo() {
        ResultadoValidacion resultado = validator.validar(
                "INF-9999,20.345.678-6,estudiante,2026-11-10,2026-11-17"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("codigo_libro", "Código no encontrado en el catálogo"),
                resultado.errores().get(0)
        );
    }

    // --- Regla 2: rut_usuario ---

    @Test
    @DisplayName("Regla 2: RUT con formato inválido (sin puntos)")
    void rutUsuarioFormatoInvalido() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20345678-6,estudiante,2026-11-10,2026-11-17"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("rut_usuario", "Formato de RUT no válido"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 2: RUT con k minúscula es inválido por formato")
    void rutUsuarioConKMinusculaInvalido() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,10.000.030-k,estudiante,2026-11-10,2026-11-17"
        );

        assertFalse(resultado.valido());
        assertEquals(
                new ErrorValidacion("rut_usuario", "Formato de RUT no válido"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 2: RUT con dígito verificador incorrecto")
    void rutUsuarioDigitoVerificadorIncorrecto() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-9,estudiante,2026-11-10,2026-11-17"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("rut_usuario", "Dígito verificador incorrecto"),
                resultado.errores().get(0)
        );
    }

    // --- Regla 3: tipo_usuario ---

    @Test
    @DisplayName("Regla 3: tipo de usuario inválido")
    void tipoUsuarioInvalido() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,invitado,2026-11-10,2026-11-17"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("tipo_usuario", "Tipo de usuario no válido"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 3: tipo de usuario en mayúsculas no es aceptado")
    void tipoUsuarioEnMayusculasInvalido() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,ESTUDIANTE,2026-11-10,2026-11-17"
        );

        assertFalse(resultado.valido());
        assertEquals(
                new ErrorValidacion("tipo_usuario", "Tipo de usuario no válido"),
                resultado.errores().get(0)
        );
    }

    // --- Regla 4: fecha_prestamo ---

    @Test
    @DisplayName("Regla 4: fecha de préstamo con fecha inexistente en el calendario")
    void fechaPrestamoInexistente() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,2026-02-30,2026-03-05"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("fecha_prestamo", "Formato de fecha no válido"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 4: fecha de préstamo con formato incorrecto")
    void fechaPrestamoFormatoIncorrecto() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,10-11-2026,2026-11-17"
        );

        assertFalse(resultado.valido());
        assertEquals(
                new ErrorValidacion("fecha_prestamo", "Formato de fecha no válido"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 4: fecha de préstamo posterior a la fecha actual")
    void fechaPrestamoPosteriorAHoy() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,2026-12-21,2026-12-25"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("fecha_prestamo", "La fecha de préstamo no puede ser posterior a la fecha actual"),
                resultado.errores().get(0)
        );
    }

    // --- Regla 5: fecha_devolucion ---

    @Test
    @DisplayName("Regla 5: fecha de devolución con formato o fecha inexistente")
    void fechaDevolucionFormatoInvalido() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-02-30"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("fecha_devolucion", "Formato de fecha no válido"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 5: fecha de devolución igual a la fecha de préstamo")
    void fechaDevolucionIgualAPrestamo() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-10"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("fecha_devolucion", "La fecha de devolución debe ser posterior a la fecha de préstamo"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 5: fecha de devolución anterior a la fecha de préstamo")
    void fechaDevolucionAnteriorAPrestamo() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-09"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("fecha_devolucion", "La fecha de devolución debe ser posterior a la fecha de préstamo"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 5: plazo excedido para estudiante (más de 7 días)")
    void fechaDevolucionPlazoExcedidoEstudiante() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-18"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("fecha_devolucion", "El plazo excede el máximo permitido para el tipo de usuario"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 5: plazo excedido para funcionario (más de 10 días)")
    void fechaDevolucionPlazoExcedidoFuncionario() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,funcionario,2026-11-10,2026-11-21"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("fecha_devolucion", "El plazo excede el máximo permitido para el tipo de usuario"),
                resultado.errores().get(0)
        );
    }

    @Test
    @DisplayName("Regla 5: plazo excedido para docente (más de 14 días)")
    void fechaDevolucionPlazoExcedidoDocente() {
        ResultadoValidacion resultado = validator.validar(
                "INF-0042,20.345.678-6,docente,2026-11-10,2026-11-25"
        );

        assertFalse(resultado.valido());
        assertEquals(1, resultado.errores().size());
        assertEquals(
                new ErrorValidacion("fecha_devolucion", "El plazo excede el máximo permitido para el tipo de usuario"),
                resultado.errores().get(0)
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
