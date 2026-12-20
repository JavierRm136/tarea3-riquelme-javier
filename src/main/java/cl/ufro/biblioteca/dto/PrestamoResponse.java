package cl.ufro.biblioteca.dto;

import java.util.List;

public sealed interface PrestamoResponse permits PrestamoResponse.Valido, PrestamoResponse.Invalido {

    boolean valido();

    String timestamp();

    record Valido(boolean valido, String mensaje, String timestamp) implements PrestamoResponse {
    }

    record Invalido(boolean valido, List<ErrorValidacion> errores, String timestamp) implements PrestamoResponse {
    }

    static PrestamoResponse exito(String mensaje, String timestamp) {
        return new Valido(true, mensaje, timestamp);
    }

    static PrestamoResponse error(List<ErrorValidacion> errores, String timestamp) {
        return new Invalido(false, errores, timestamp);
    }
}
