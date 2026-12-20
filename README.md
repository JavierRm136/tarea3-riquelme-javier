# Tarea 3 - Ingeniería de Software (Biblioteca Central UFRO)

- **Estudiante:** Javier Riquelme
- **Usuario de GitHub:** JavierRm136

## Descripción
Sistema de validación de solicitudes de préstamo de libros para la Biblioteca Central de la Universidad de La Frontera, desarrollado con **Java 21**, **Spring Boot 4.1.1** y **Maven** siguiendo Desarrollo Guiado por Pruebas (TDD).

## Ejecución del proyecto
Desde IntelliJ IDEA, ejecutar la clase principal `cl.ufro.biblioteca.BibliotecaApplication` (o con Maven: `mvn spring-boot:run`). El servidor quedará disponible en `http://localhost:8080`.

## Ejemplo de llamada con `curl`

### Solicitud válida (HTTP 200)
```bash
curl -X POST http://localhost:8080/api/prestamos/validar \
  -H "Content-Type: application/json" \
  -d '{"cadena": "INF-0042,20.345.678-6,estudiante,2026-11-10,2026-11-17"}'
```

Respuesta esperada:
```json
{
  "valido": true,
  "mensaje": "Préstamo validado correctamente",
  "timestamp": "2026-12-20T18:00:00Z"
}
```

### Solicitud con errores de validación (HTTP 200)
```bash
curl -X POST http://localhost:8080/api/prestamos/validar \
  -H "Content-Type: application/json" \
  -d '{"cadena": "INF-0042,20.345.678-9,estudiante,2026-11-10,2026-11-25"}'
```

### Solicitud sin 5 campos (HTTP 400)
```bash
curl -X POST http://localhost:8080/api/prestamos/validar \
  -H "Content-Type: application/json" \
  -d '{"cadena": "INF-0042,20.345.678-6,estudiante"}'
```

## Informe SonarQube
*(Se completará al ejecutar el análisis inicial y el análisis final tras las mejoras en la rama `feature/SonarQube`)*
