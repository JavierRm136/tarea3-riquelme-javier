package cl.ufro.biblioteca.repository;

import org.springframework.stereotype.Repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Repository
public class CatalogoLibros {

    private static final String RUTA_CATALOGO = "/libros.csv";

    private final Set<String> codigos;

    public CatalogoLibros() {
        this.codigos = cargarCodigos();
    }

    private Set<String> cargarCodigos() {
        Set<String> resultado = new HashSet<>();
        InputStream stream = getClass().getResourceAsStream(RUTA_CATALOGO);
        if (stream == null) {
            return Collections.emptySet();
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            // Omitir línea de cabecera (codigo,titulo)
            String linea = reader.readLine();
            while ((linea = reader.readLine()) != null) {
                if (!linea.isBlank()) {
                    String[] partes = linea.split(",");
                    resultado.add(partes[0].trim());
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el archivo de catálogo " + RUTA_CATALOGO, e);
        }
        return Set.copyOf(resultado);
    }

    public boolean existeCodigo(String codigo) {
        return codigos.contains(codigo);
    }
}
