# SistemaPrestamoFinancieroG4

Aplicación de escritorio para la gestión de clientes, préstamos y cronogramas de pago, desarrollada en Java con Swing y el patrón MVC.

## 1. Descripción

El sistema permite iniciar sesión como Analista de Crédito, gestionar clientes, registrar préstamos financieros y generar su cronograma de pagos. La interfaz está construida con Swing y el tema FlatLaf; la persistencia se realiza con JDBC sobre SQL Server.

El proyecto es un **proyecto Java with Ant de Apache NetBeans**: no usa Maven ni Gradle.

## 2. Tecnologías

| Componente | Tecnología |
|---|---|
| Lenguaje | Java SE (el proyecto declara `javac.source=26`) |
| IDE | Apache NetBeans |
| Sistema de construcción | Apache Ant (`build.xml` + `nbproject/`) |
| Arquitectura | MVC en capas (`modelo`, `vista`, `controlador`, `persistencia`) |
| Interfaz gráfica | Java Swing + FlatLaf 3.7.2 + JCalendar 1.4 + AbsoluteLayout |
| Acceso a datos | JDBC con procedimientos almacenados y SQL directo |
| Base de datos | Microsoft SQL Server |
| Seguridad | BCrypt (`jbcrypt` 0.4) para contraseñas |
| Pruebas | JUnit 4.13.2 + Hamcrest 1.3 |
| Análisis estático | SonarQube + `sonar-scanner` |
| Control de versiones | Git y GitHub |

## 3. Requisitos previos

- **JDK 26** (o ajustar `javac.source` y `javac.target` en `nbproject/project.properties` si se usa otro JDK).
- **Apache NetBeans** (recomendado) o Apache Ant en el `PATH`.
- **SQL Server** con autenticación de Windows habilitada y la base de datos `BDGestionCliente` creada.
- El driver `mssql-jdbc-13.6.0.jre11.jar` y la librería nativa `mssql-jdbc_auth-13.6.0.x64.dll` incluidos en `lib/` (necesarios para `integratedSecurity=true`).

## 4. Estructura del proyecto

```text
sistema-prestamo/
├── src/
│   └── sistemaprestamo/
│       ├── Principal.java          # Punto de entrada (main)
│       ├── modelo/                 # Entidades y reglas de negocio
│       │   ├── Cliente.java
│       │   ├── Prestamo.java
│       │   ├── Cronograma.java
│       │   ├── DetalleCronograma.java
│       │   ├── TipoPrestamo.java
│       │   ├── ItemCatalogo.java
│       │   ├── Usuario.java
│       │   ├── Sesion.java
│       │   ├── MontoInvalidoException.java
│       │   └── CronogramaInconsistenteException.java
│       ├── vista/                  # Formularios Swing (+ archivos .form)
│       │   ├── FrmLogin.java
│       │   ├── FrmMenuOpcion.java
│       │   ├── FrmClientes.java
│       │   ├── FrmRegistroPrestamo.java
│       │   └── FrmCronogramaPagos.java
│       ├── controlador/            # Coordinación entre vista y modelo
│       │   ├── LoginController.java
│       │   ├── MenuController.java
│       │   ├── ClienteController.java
│       │   ├── PrestamoController.java
│       │   └── CronogramaController.java
│       ├── persistencia/           # Acceso a datos (patrón DAO)
│       │   ├── Conexion.java
│       │   ├── ClienteDAO.java
│       │   ├── PrestamoDAO.java
│       │   ├── CronogramaDAO.java
│       │   ├── CatalogoDAO.java
│       │   └── UsuarioDAO.java
│       └── img/                    # Recursos gráficos
├── test/
│   └── sistemaprestamo/
│       ├── modelo/                 # Pruebas unitarias (JUnit)
│       │   ├── ClienteTest.java
│       │   ├── PrestamoTest.java
│       │   ├── CronogramaTest.java
│       │   └── UsuarioTest.java
│       └── persistencia/
│           └── TestConexion.java   # Verificación manual de la conexión
├── lib/                            # JARs, script SQL y respaldo de la BD
├── nbproject/                      # Configuración generada por NetBeans
├── build.xml                       # Script de construcción de Ant
├── manifest.mf
├── sonar-project.properties        # Configuración de análisis estático
└── README.md
```

## 5. Responsabilidad de los paquetes

### `modelo`

Entidades y reglas de negocio. No conoce la base de datos ni la interfaz.

- `Cliente`: datos del cliente, validación de documento, mayoría de edad y reglas para desactivarlo.
- `Prestamo`: validación de condiciones (monto, plazo, TEA), restricciones del cliente, cálculo de TEM, cuota fija (método francés) y generación del cronograma.
- `Cronograma` y `DetalleCronograma`: cuotas generadas y verificación de consistencia matemática.
- `Usuario` y `Sesion`: autenticación (RN-07) y sesión del Analista de Crédito.

### `vista`

Formularios Swing. No ejecutan SQL: delegan en el controlador.

### `controlador`

Ordenan los pasos entre la vista, el modelo y la persistencia, y traducen las excepciones en mensajes para el usuario.

### `persistencia`

Clases DAO con JDBC. `Conexion` centraliza la URL de conexión y la generación de códigos correlativos.

## 6. Base de datos

La base de datos se llama **`BDGestionCliente`** y se organiza en cinco esquemas:

| Esquema | Contenido |
|---|---|
| `Seguridad` | `Usuarios` (contraseña almacenada como hash BCrypt) |
| `Personal` | `Analistas` |
| `Cliente` | `Clientes`, `TiposDocumento`, `EstadosCiviles` |
| `Prestamo` | `Prestamos`, `TiposPrestamo`, `PoliticaCredito`, `ModalidadesPago`, `Monedas`, `Garantias`, `EstadosPrestamo` |
| `Cronograma` | `Cronogramas`, `DetalleCronograma` |

Incluye los procedimientos `Cliente.sp_Cliente_Listar`, `sp_Cliente_Registrar`, `sp_Cliente_Actualizar` y `sp_Cliente_Desactivar`.

El script de creación está en `lib/BD_Sistema_Prestamo.sql`.

### Configuración de la conexión

Los parámetros están en `src/sistemaprestamo/persistencia/Conexion.java`:

```java
private static final String SERVIDOR = "DESKTOP-17KJMAR\\SQL2025";
private static final String BASE_DATOS = "BDGestionCliente";
```

La conexión usa autenticación integrada de Windows (`integratedSecurity=true`) con cifrado y `trustServerCertificate=true`, por lo que **no se almacenan contraseñas** en el código. Ajusta `SERVIDOR` y `BASE_DATOS` a tu entorno.

Para verificar la conexión de forma manual, ejecuta `test/sistemaprestamo/persistencia/TestConexion.java`.

## 7. Compilación y ejecución

Desde NetBeans: **Clean and Build** (`Shift+F11`) y **Run** (`F6`).

Desde la línea de comandos, con Ant instalado:

```bash
ant clean compile test   # compila el código y las pruebas
ant                      # genera dist/SistemaPrestamoFinancieroG4.jar
```

Para ejecutar el JAR generado (desde la carpeta `dist`, que contiene `lib/`):

```bash
cd dist
java -jar SistemaPrestamoFinancieroG4.jar
```

## 8. Pruebas unitarias

Las pruebas están en `test/` y usan JUnit 4. Se pueden ejecutar con la acción **Test** de NetBeans o con `ant test`.

Suites actuales: `ClienteTest`, `PrestamoTest`, `CronogramaTest` y `UsuarioTest` (171 casos).

> Nota: `PrestamoTest` incluye dos pruebas que documentan un defecto conocido de redondeo (`testDefectoMontoPequenoRedondeaACero` y `testDefectoTeaPequenaRedondeaACero`). Fallan a propósito hasta que se defina la regla de negocio.

## 9. Análisis estático con SonarQube

El proyecto incluye `sonar-project.properties`, por lo que no hace falta pasar parámetros por línea de comandos.

### Requisitos

- Servidor SonarQube accesible en `http://localhost:9000`.
- `sonar-scanner` instalado y en el `PATH`.
- Un token de análisis creado en SonarQube (*My Account → Security*).

### Pasos

1. Compilar para generar el bytecode que analiza Sonar:

   ```bash
   ant clean compile test
   ```

2. Definir el token como variable de entorno (no lo escribas en el repositorio):

   ```bash
   set SONAR_TOKEN=tu_token
   ```

3. Ejecutar el escáner desde la raíz del proyecto:

   ```bash
   sonar-scanner
   ```

### Configuración

`sonar-project.properties` define:

- `sonar.sources=src` y `sonar.tests=test`.
- `sonar.java.binaries=build/classes` y `sonar.java.test.binaries=build/test/classes`.
- Las dependencias de `lib/` como librerías de análisis.
- Exclusiones de los archivos `.form` de NetBeans y de `src/sistemaprestamo/img/`.

Si tu versión de SonarQube no reconoce Java 26, descomenta `sonar.java.source` en el archivo y ajusta el valor.

## 10. Control de versiones

```bash
git status
git add .
git commit -m "Descripción del cambio"
git push
```

Reglas del repositorio:

- `build/`, `dist/`, `out/` y `nbproject/private/` están ignorados: son artefactos regenerables.
- No se versionan contraseñas ni tokens de SonarQube.
- Los JAR de `lib/` sí se versionan para que el proyecto compile sin descargas adicionales.

## 11. Estado actual

Implementado:

- Inicio de sesión con BCrypt y control de sesión del analista.
- Gestión de clientes: registrar, actualizar, desactivar y buscar.
- Registro de préstamos con validación de reglas de negocio (RN-01 a RN-08).
- Generación y consulta del cronograma de pagos con verificación de consistencia.

Pendiente:

- Módulos de reportes y configuración (marcados como "en construcción" en el menú).
- Definición de la política de redondeo para montos y tasas muy pequeñas.
