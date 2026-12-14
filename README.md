# ReservaHotel

Este es el trabajo de Prácticas III: un sistema de escritorio para gestionar las reservas de un hotel.

## Que puede hacer el sistema

- Iniciar sesión con usuario y contraseña (guardo las contraseñas cifradas con BCrypt).
- Trabajar con dos roles: Administrador y Recepcionista. Solo el Administrador ve la gestión de usuarios.
- Administrar clientes, habitaciones y usuarios.
- Crear reservas, confirmar el pago, anularlas o borrarlas.
- Ver un resumen con clientes registrados, habitaciones y reservas activas.

## Tecnologias

- Java 24
- JavaFX 21
- MySQL / MariaDB
- Maven

## Organizacion

- `controllers`: la lógica de cada pantalla.
- `dao`: las consultas a la base de datos.
- `models`: las clases del dominio.
- `util`: la conexión y la creación del usuario de prueba.
- `resources`: las pantallas en FXML y el script de la base.
