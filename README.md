
# VetCare | Sistema de Gestión Veterinaria

![VetCare](src/main/resources/images/logo.png)

## Descripción

VetCare es una aplicación de escritorio desarrollada en Java y JavaFX para la gestión de clínicas veterinarias, utilizando PostgreSQL alojado en Supabase y Supabase Auth para la autenticación de usuarios.

El proyecto aplica programación orientada a objetos, arquitectura por capas, patrones de diseño y pruebas automatizadas.

## Funcionalidades

- Autenticación de usuarios.
- Gestión de dueños y mascotas.
- Programación y cancelación de citas veterinarias.
- Registro de atención veterinaria.
- Cálculo de tarifas y cobros.
- Generación de reportes.
- Exportación de reportes en CSV y PDF.

## Tecnologías utilizadas

| Tecnología | Propósito |
|---|---|
| Java 25 | Lenguaje de programación |
| JavaFX 25 | Interfaz gráfica |
| FXML | Diseño de vistas |
| CSS | Estilos visuales |
| PostgreSQL | Base de datos relacional |
| Supabase | Base de datos y autenticación |
| JDBC | Conexión con la base de datos |
| Maven | Gestión de dependencias |
| JUnit 5 | Pruebas automatizadas |
| Dotenv | Configuración del entorno |
| Git y GitHub | Control de versiones |

## Arquitectura del proyecto

VetCare utiliza una arquitectura por capas para separar la interfaz gráfica, la lógica de negocio y el acceso a datos.

| Paquete | Responsabilidad |
|---|---|
| config | Configuración y conexión a la base de datos |
| domain | Entidades del sistema |
| exception | Excepciones personalizadas |
| repository | Acceso a datos |
| service | Lógica de negocio |
| strategy | Estrategias de cálculo de tarifas |
| report | Generación y exportación de reportes |
| ui | Controladores de JavaFX |
| util | Funciones auxiliares |

## Patrones de diseño

- **Singleton:** gestión de la instancia de conexión a la base de datos.
- **Repository:** separación de la lógica de acceso a datos.
- **Strategy:** cálculo de tarifas estándar y de emergencia.
- **Factory:** creación de exportadores de reportes.
- **Observer:** notificaciones de citas próximas.

## Capturas de la aplicación

### Inicio de sesión

![Inicio de sesión](docs/screenshots/login.png)

### Gestión de dueños

![Dueños](docs/screenshots/duenos.png)

### Gestión de mascotas

![Mascotas](docs/screenshots/mascotas.png)

### Gestión de citas

![Citas](docs/screenshots/citas.png)

### Reportes

![Reportes](docs/screenshots/reportes.png)

## Requisitos

- JDK 25.
- Apache Maven.
- Git.
- Proyecto configurado en Supabase.

## Instalación y configuración

### 1. Clonar el repositorio

```bash
git clone https://github.com/ArturoVarona/vetcare.git
cd vetcare
```

### 2. Configurar la base de datos

Ejecutar los scripts SQL disponibles en la carpeta `database`:

- `01_schema.sql`
- `02_seed.sql`

Configurar los usuarios correspondientes en Supabase Auth.

### 3. Configurar las variables de entorno

Crear una copia del archivo `.env.example` con el nombre `.env`.

En PowerShell:

```powershell
Copy-Item .env.example .env
```

Completar las variables con las credenciales del proyecto de Supabase.

El archivo `.env` no debe compartirse ni subirse al repositorio.

## Compilación

```bash
mvn clean compile
```

## Ejecución

```bash
mvn clean javafx:run
```

## Pruebas automatizadas

El proyecto incluye pruebas desarrolladas con JUnit 5 para verificar:

- Conexión con PostgreSQL.
- Autenticación de usuarios.
- Operaciones CRUD.
- Patrones de diseño.
- Exportación de reportes CSV.

Para ejecutar las pruebas de patrones de diseño:

```bash
mvn -Dtest=PatternsTest test
```

Las pruebas de integración requieren una base de datos de pruebas correctamente configurada.

## Estado del proyecto

Proyecto funcional en proceso de mejora continua, enfocado en la calidad del código, seguridad, documentación y buenas prácticas de desarrollo de software.

