package cl.ufro.biblioteca.dto;

import java.util.List;

public record ResultadoValidacion(
        boolean valido,
        boolean errorFormatoCadena,
        List<ErrorValidacion> errores
) {
}
