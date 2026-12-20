package cl.ufro.biblioteca.controller;

import cl.ufro.biblioteca.dto.PrestamoRequest;
import cl.ufro.biblioteca.dto.PrestamoResponse;
import cl.ufro.biblioteca.dto.ResultadoValidacion;
import cl.ufro.biblioteca.service.PrestamoValidator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@RestController
@RequestMapping("/api/prestamos")
public class PrestamoController {

    private static final String MENSAJE_EXITO = "Préstamo validado correctamente";

    private final PrestamoValidator prestamoValidator;

    public PrestamoController(PrestamoValidator prestamoValidator) {
        this.prestamoValidator = prestamoValidator;
    }

    @PostMapping("/validar")
    public ResponseEntity<PrestamoResponse> validar(@RequestBody(required = false) PrestamoRequest request) {
        String cadena = (request != null) ? request.cadena() : null;
        ResultadoValidacion resultado = prestamoValidator.validar(cadena);
        String timestamp = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();

        if (resultado.valido()) {
            return ResponseEntity.ok(PrestamoResponse.exito(MENSAJE_EXITO, timestamp));
        }

        PrestamoResponse respuestaError = PrestamoResponse.error(resultado.errores(), timestamp);
        if (resultado.errorFormatoCadena()) {
            return ResponseEntity.badRequest().body(respuestaError);
        }
        return ResponseEntity.ok(respuestaError);
    }
}
