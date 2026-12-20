package cl.ufro.biblioteca.service;

import cl.ufro.biblioteca.dto.ErrorValidacion;
import cl.ufro.biblioteca.dto.ResultadoValidacion;
import cl.ufro.biblioteca.repository.CatalogoLibros;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class PrestamoValidator {

    private final CatalogoLibros catalogoLibros;
    private final Clock clock;

    @Autowired
    public PrestamoValidator(CatalogoLibros catalogoLibros) {
        this(catalogoLibros, Clock.systemDefaultZone());
    }

    public PrestamoValidator(CatalogoLibros catalogoLibros, Clock clock) {
        this.catalogoLibros = catalogoLibros;
        this.clock = clock;
    }

    public ResultadoValidacion validar(String cadena) {
        if (cadena == null) {
            return new ResultadoValidacion(false, true,
                    List.of(new ErrorValidacion("cadena", "La cadena debe contener exactamente 5 campos")));
        }

        String[] campos = cadena.split(",", -1);
        if (campos.length != 5) {
            return new ResultadoValidacion(false, true,
                    List.of(new ErrorValidacion("cadena", "La cadena debe contener exactamente 5 campos")));
        }

        List<ErrorValidacion> errores = new ArrayList<>();

        // 1. Código de libro
        String codigoLibro = campos[0];
        if (!codigoLibro.matches("^[A-Z]{3}-\\d{4}$")) {
            errores.add(new ErrorValidacion("codigo_libro", "Formato de código no válido"));
        } else if (!catalogoLibros.existeCodigo(codigoLibro)) {
            errores.add(new ErrorValidacion("codigo_libro", "Código no encontrado en el catálogo"));
        }

        // 2. RUT del usuario
        String rut = campos[1];
        if (!rut.matches("^\\d{1,2}\\.\\d{3}\\.\\d{3}-[0-9K]$")) {
            errores.add(new ErrorValidacion("rut_usuario", "Formato de RUT no válido"));
        } else {
            String[] partesRut = rut.split("-");
            String cuerpo = partesRut[0].replace(".", "");
            String dvIngresado = partesRut[1];
            int suma = 0;
            int multiplicador = 2;
            for (int i = cuerpo.length() - 1; i >= 0; i--) {
                suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplicador;
                multiplicador = (multiplicador == 7) ? 2 : multiplicador + 1;
            }
            int resto = 11 - (suma % 11);
            String dvEsperado;
            if (resto == 11) {
                dvEsperado = "0";
            } else if (resto == 10) {
                dvEsperado = "K";
            } else {
                dvEsperado = String.valueOf(resto);
            }
            if (!dvEsperado.equals(dvIngresado)) {
                errores.add(new ErrorValidacion("rut_usuario", "Dígito verificador incorrecto"));
            }
        }

        // 3. Tipo de usuario
        String tipoUsuario = campos[2];
        boolean tipoUsuarioValido = tipoUsuario.equals("estudiante")
                || tipoUsuario.equals("docente")
                || tipoUsuario.equals("funcionario");
        if (!tipoUsuarioValido) {
            errores.add(new ErrorValidacion("tipo_usuario", "Tipo de usuario no válido"));
        }

        // 4. Fecha de préstamo
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(ResolverStyle.STRICT);
        String fechaPrestamoStr = campos[3];
        LocalDate fechaPrestamo = null;
        boolean fechaPrestamoValida = false;
        if (!fechaPrestamoStr.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
            errores.add(new ErrorValidacion("fecha_prestamo", "Formato de fecha no válido"));
        } else {
            try {
                fechaPrestamo = LocalDate.parse(fechaPrestamoStr, formatter);
                if (fechaPrestamo.isAfter(LocalDate.now(clock))) {
                    errores.add(new ErrorValidacion("fecha_prestamo",
                            "La fecha de préstamo no puede ser posterior a la fecha actual"));
                } else {
                    fechaPrestamoValida = true;
                }
            } catch (DateTimeParseException e) {
                errores.add(new ErrorValidacion("fecha_prestamo", "Formato de fecha no válido"));
            }
        }

        // 5. Fecha de devolución
        String fechaDevolucionStr = campos[4];
        LocalDate fechaDevolucion = null;
        if (!fechaDevolucionStr.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
            errores.add(new ErrorValidacion("fecha_devolucion", "Formato de fecha no válido"));
        } else {
            try {
                fechaDevolucion = LocalDate.parse(fechaDevolucionStr, formatter);
            } catch (DateTimeParseException e) {
                errores.add(new ErrorValidacion("fecha_devolucion", "Formato de fecha no válido"));
            }
        }

        if (fechaDevolucion != null && fechaPrestamoValida && tipoUsuarioValido) {
            if (!fechaDevolucion.isAfter(fechaPrestamo)) {
                errores.add(new ErrorValidacion("fecha_devolucion",
                        "La fecha de devolución debe ser posterior a la fecha de préstamo"));
            } else {
                long dias = ChronoUnit.DAYS.between(fechaPrestamo, fechaDevolucion);
                int plazoMaximo = 0;
                if (tipoUsuario.equals("estudiante")) {
                    plazoMaximo = 7;
                } else if (tipoUsuario.equals("funcionario")) {
                    plazoMaximo = 10;
                } else if (tipoUsuario.equals("docente")) {
                    plazoMaximo = 14;
                }
                if (dias > plazoMaximo) {
                    errores.add(new ErrorValidacion("fecha_devolucion",
                            "El plazo excede el máximo permitido para el tipo de usuario"));
                }
            }
        }

        return new ResultadoValidacion(errores.isEmpty(), false, errores);
    }
}
