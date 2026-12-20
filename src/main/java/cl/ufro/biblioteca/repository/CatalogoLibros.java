package cl.ufro.biblioteca.repository;

import org.springframework.stereotype.Repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

@Repository
public class CatalogoLibros {

    private final Set<String> codigos = new HashSet<>();

    public CatalogoLibros() {
        InputStream stream = getClass().getResourceAsStream("/libros.csv");
        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String linea = reader.readLine(); // saltar cabecera
                while ((linea = reader.readLine()) != null) {
                    if (!linea.isBlank()) {
                        String[] partes = linea.split(",");
                        codigos.add(partes[0].trim());
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer libros.csv", e);
            }
        }
    }

    public boolean existeCodigo(String codigo) {
        return codigos.contains(codigo);
    }
}
