package cl.ufro.biblioteca.service;

import cl.ufro.biblioteca.dto.ResultadoValidacion;
import cl.ufro.biblioteca.repository.CatalogoLibros;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;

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
        throw new UnsupportedOperationException("No implementado aún");
    }
}
