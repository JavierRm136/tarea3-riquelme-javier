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
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class PrestamoValidator {

    private static final int CANTIDAD_CAMPOS_ESPERADA = 5;
    private static final String CAMPO_CADENA = "cadena";
    private static final String CAMPO_CODIGO_LIBRO = "codigo_libro";
    private static final String CAMPO_RUT_USUARIO = "rut_usuario";
    private static final String CAMPO_TIPO_USUARIO = "tipo_usuario";
    private static final String CAMPO_FECHA_PRESTAMO = "fecha_prestamo";
    private static final String CAMPO_FECHA_DEVOLUCION = "fecha_devolucion";
    private static final String MSG_FORMATO_FECHA_NO_VALIDO = "Formato de fecha no válido";
    private static final Pattern PATRON_CODIGO_LIBRO = Pattern.compile("^[A-Z]{3}-\\d{4}$");
    private static final Pattern PATRON_RUT = Pattern.compile("^\\d{1,2}\\.\\d{3}\\.\\d{3}-[0-9K]$");
    private static final Pattern PATRON_FECHA = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);

    private static final Map<String, Integer> PLAZOS_MAXIMOS = Map.of(
            "estudiante", 7,
            "funcionario", 10,
            "docente", 14
    );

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
            return errorEstructuraCadena();
        }

        String[] campos = cadena.split(",", -1);
        if (campos.length != CANTIDAD_CAMPOS_ESPERADA) {
            return errorEstructuraCadena();
        }

        List<ErrorValidacion> errores = new ArrayList<>();

        validarCodigoLibro(campos[0], errores);
        validarRut(campos[1], errores);
        boolean tipoUsuarioValido = validarTipoUsuario(campos[2], errores);
        LocalDate fechaPrestamoValida = validarFechaPrestamo(campos[3], errores);
        validarFechaDevolucion(campos[4], fechaPrestamoValida, tipoUsuarioValido, campos[2], errores);

        return new ResultadoValidacion(errores.isEmpty(), false, List.copyOf(errores));
    }

    private ResultadoValidacion errorEstructuraCadena() {
        return new ResultadoValidacion(
                false,
                true,
                List.of(new ErrorValidacion(CAMPO_CADENA, "La cadena debe contener exactamente 5 campos"))
        );
    }

    private void validarCodigoLibro(String codigoLibro, List<ErrorValidacion> errores) {
        if (!PATRON_CODIGO_LIBRO.matcher(codigoLibro).matches()) {
            errores.add(new ErrorValidacion(CAMPO_CODIGO_LIBRO, "Formato de código no válido"));
            return;
        }
        if (!catalogoLibros.existeCodigo(codigoLibro)) {
            errores.add(new ErrorValidacion(CAMPO_CODIGO_LIBRO, "Código no encontrado en el catálogo"));
        }
    }

    private void validarRut(String rut, List<ErrorValidacion> errores) {
        if (!PATRON_RUT.matcher(rut).matches()) {
            errores.add(new ErrorValidacion(CAMPO_RUT_USUARIO, "Formato de RUT no válido"));
            return;
        }
        String[] partes = rut.split("-");
        String cuerpoNumerico = partes[0].replace(".", "");
        String dvIngresado = partes[1];
        if (!calcularDigitoVerificador(cuerpoNumerico).equals(dvIngresado)) {
            errores.add(new ErrorValidacion(CAMPO_RUT_USUARIO, "Dígito verificador incorrecto"));
        }
    }

    private String calcularDigitoVerificador(String cuerpoNumerico) {
        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpoNumerico.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpoNumerico.charAt(i)) * multiplicador;
            multiplicador = (multiplicador == 7) ? 2 : multiplicador + 1;
        }
        int resto = 11 - (suma % 11);
        if (resto == 11) {
            return "0";
        }
        if (resto == 10) {
            return "K";
        }
        return String.valueOf(resto);
    }

    private boolean validarTipoUsuario(String tipoUsuario, List<ErrorValidacion> errores) {
        if (!PLAZOS_MAXIMOS.containsKey(tipoUsuario)) {
            errores.add(new ErrorValidacion(CAMPO_TIPO_USUARIO, "Tipo de usuario no válido"));
            return false;
        }
        return true;
    }

    private LocalDate validarFechaPrestamo(String fechaStr, List<ErrorValidacion> errores) {
        LocalDate fecha = parsearFecha(fechaStr);
        if (fecha == null) {
            errores.add(new ErrorValidacion(CAMPO_FECHA_PRESTAMO, MSG_FORMATO_FECHA_NO_VALIDO));
            return null;
        }
        if (fecha.isAfter(LocalDate.now(clock))) {
            errores.add(new ErrorValidacion(CAMPO_FECHA_PRESTAMO,
                    "La fecha de préstamo no puede ser posterior a la fecha actual"));
            return null;
        }
        return fecha;
    }

    private void validarFechaDevolucion(
            String fechaStr,
            LocalDate fechaPrestamoValida,
            boolean tipoUsuarioValido,
            String tipoUsuario,
            List<ErrorValidacion> errores
    ) {
        LocalDate fechaDevolucion = parsearFecha(fechaStr);
        if (fechaDevolucion == null) {
            errores.add(new ErrorValidacion(CAMPO_FECHA_DEVOLUCION, MSG_FORMATO_FECHA_NO_VALIDO));
            return;
        }
        if (fechaPrestamoValida == null || !tipoUsuarioValido) {
            return;
        }
        if (!fechaDevolucion.isAfter(fechaPrestamoValida)) {
            errores.add(new ErrorValidacion(CAMPO_FECHA_DEVOLUCION,
                    "La fecha de devolución debe ser posterior a la fecha de préstamo"));
            return;
        }
        long diasPrestamo = ChronoUnit.DAYS.between(fechaPrestamoValida, fechaDevolucion);
        int plazoMaximo = PLAZOS_MAXIMOS.get(tipoUsuario);
        if (diasPrestamo > plazoMaximo) {
            errores.add(new ErrorValidacion(CAMPO_FECHA_DEVOLUCION,
                    "El plazo excede el máximo permitido para el tipo de usuario"));
        }
    }

    private LocalDate parsearFecha(String fechaStr) {
        if (!PATRON_FECHA.matcher(fechaStr).matches()) {
            return null;
        }
        try {
            return LocalDate.parse(fechaStr, FORMATO_FECHA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
