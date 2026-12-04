# Resumen técnico de la refactorización: Sistema Préstamo Financiero G4

**Repositorio:** `sistema-prestamo` · rama `master` · base: commit `9dc8d8c` («add JaCoCo test coverage»)
**Fuentes usadas:** informe adjunto `Informe_Analisis_Codigo_sistema-prestamo.pdf` (24 págs., 41 hallazgos), issues y brechas de cobertura de Sonar indicados en el encargo, y el código y las pruebas del repositorio.
**Verificación:** `ant clean compile test` con JDK 23 y cobertura medida con JaCoCo (`tools/jacoco`), igual que en `escanear.ps1`.

---

## 1. Resultado en cifras

| Métrica | Antes | Después |
|---|---|---|
| Pruebas JUnit | 182 (180 pasan, **2 fallan**) | **250 (250 pasan)** |
| Suites de prueba | 4 | 5 (nueva: `ItemCatalogoTest`) |
| Cobertura de líneas del paquete `modelo` | 81,9 % | **95,4 %** |
| Cobertura de ramas del paquete `modelo` | n/d | **96,5 %** |
| Métodos en `Prestamo` | 66 | **34** (límite de Sonar: 35) |
| Líneas de `Prestamo.java` | 699 | 227 |
| Advertencias del compilador (`-Xlint:all`) | 25 | 25 (ninguna nueva) |
| `package-info.java` | 0 | 5 |

---

## 2. Fase 1: división de `Prestamo` y reglas de diseño

### 2.1 División de `Prestamo` (66 métodos → 5 clases)

El informe señala que `Prestamo` mezcla datos, validación, elegibilidad del cliente y cálculo financiero (CS-01, GR-04, SO-01). Cada responsabilidad pasó a su propia clase:

| Clase resultante | Responsabilidad | Métodos | Origen |
|---|---|---|---|
| `Prestamo` | Entidad: datos, `estaVigente`, `estaEnMora`, `tienePlazoEntero` | 34 | Clase original reducida |
| `ValidadorPrestamo` | RN-02, RN-04, RN-05, RN-08 y CP04 a CP08 | 17 | `validar`, `validarCondiciones`, `validarMonto`, `validarPlazoYTasa`, `montoCumple`, `plazoCumple`, `teaCumple`, `validarFechaDesembolso`, `validarPuedeGenerarCronograma` |
| `ElegibilidadCliente` | RN-01 y RN-06 (situación del cliente) | 3 | `obtenerRestriccionCliente`, `validarCliente` |
| `CalculadoraCuotaFrancesa` | TEM, cuota fija, interés y cronograma | 5 | `calcularTem`, `calcularCuotaFija`, `calcularInteres`, `generarCronograma` (recomendación **R8** del informe) |
| `NombresPrestamo` | Nombres descriptivos que solo se muestran (cliente, tipo, modalidad y símbolo de moneda) | 8 | Getters y setters que se movieron |

Ajustes en `Prestamo`:
- Se quitó el constructor vacío explícito.
- Se quitó `setPlazoCuotas(int)`, que duplicaba `setPlazo(BigDecimal)`; con eso se unifica el término «plazo» (DD-05).

**Referencias actualizadas:** `PrestamoController`, `CronogramaController`, `PrestamoDAO`, `FrmCronogramaPagos`, `FrmRegistroPrestamo`, `PrestamoTest` y `CronogramaTest`.

**Magic numbers `2` y `4` de `Prestamo`:** pasaron a `ValidadorPrestamo.ESCALA_MONEDA` y `ValidadorPrestamo.ESCALA_TEA`. También se nombraron `LONGITUD_MAXIMA_TEXTO = 255`, `CIEN` y `MESES_POR_ANIO = 12.0`.

### 2.2 `Cliente`
- **Unicode-aware character classes:** las expresiones del correo y del pasaporte ahora son `Pattern` precompilados con `Pattern.UNICODE_CHARACTER_CLASS`.
  - Las clases se escriben de forma explícita (`[A-Za-z0-9_...]`), así que la regla no cambia: el correo con tilde y el pasaporte con Ñ se siguen rechazando como en la v2. Hay dos pruebas de caracterización nuevas en `ClienteTest` que lo demuestran.

### 2.3 `Conexion`
| Issue de Sonar | Solución |
|---|---|
| The ternary operator should not be used | `leer()` usa `if`/`else` |
| Either log or rethrow this exception | El `IOException` se registra con su causa: `LOGGER.log(Level.WARNING, excepcion, ...)` |
| Standard outputs should not be used directly to log | `System.err` se reemplazó por `java.util.logging.Logger` |
| Member variable visibility should be specified | `ENV_SERVIDOR`, `ENV_BASE_DATOS`, `ARCHIVO_CONFIG`, `SERVIDOR_POR_DEFECTO` y `BASE_DATOS_POR_DEFECTO` ahora son `private static final` |
| Local-Variable Type Inference should be used | `var propiedades = new Properties();` |

### 2.4 `PrestamoDAO`
- **Checked exceptions should not be thrown:**
  - Ningún método público declara ni lanza `SQLException` o `Exception`.
  - Cada `SQLException` se traduce a `IllegalStateException(mensaje original, causa)`, así que el mensaje que ve el usuario no cambia.
  - El `catch (SQLException | RuntimeException)` que relanzaba `Exception` se dividió en dos `catch`, y ambos siguen haciendo rollback.
- **Magic numbers 2 a 6 (y 7 a 13):** se reemplazaron por constantes con nombre:
  - `PARAM_BLOQUEO_*` para los parámetros de `sp_getapplock`.
  - `PARAM_CODIGO` … `PARAM_ESTADO` para el `INSERT`.
  - `PARAM_FILTRO` para las consultas filtradas.
- **Métodos `static`:** `iniciarTransaccion`, `bloquearCodigoPrestamo` y `revertir`, además de `errorDeBaseDeDatos`, que es nuevo.
- **Controladores ajustados:** `PrestamoController` y `CronogramaController` capturan `IllegalStateException` junto con `SQLException` y muestran el mismo mensaje «Error de base de datos» (CA-07).

### 2.5 `CronogramaDAO`
- `revertir` ahora es `static`.

---

## 3. Fase 2: estilo y documentación

### 3.1 `package-info.java` con Javadoc
Se crearon en `sistemaprestamo`, `sistemaprestamo.controlador`, `sistemaprestamo.vista`, `sistemaprestamo.modelo` y `sistemaprestamo.persistencia`.

### 3.2 Formato con indentación de 2 espacios
**Archivos formateados:**
- `Prestamo` y las 4 clases resultantes.
- `LoginController`, `MenuController` y `PrestamoController`.
- `Cliente`, `Cronograma` e `ItemCatalogo`.
- `ClienteDAO`, `Conexion`, `CronogramaDAO` y `PrestamoDAO`.

| Regla de Sonar | Qué se hizo |
|---|---|
| An open curly brace should be located at the beginning of a line | Todas las `{` de apertura quedan en su propia línea |
| Close curly brace and the next "else", "catch" and "finally" keywords should be on two different lines | `}` y `else`/`catch`/`finally` van en líneas separadas |
| Source code should be indented consistently | Indentación de 2 espacios (8→4, 12→6, 16→8, 20→10) |
| Files should end with a newline | Todos los archivos terminan en salto de línea |

El formato se aplicó con un script y se comprobó compilando y ejecutando las 250 pruebas. No cambia el comportamiento.

---

## 4. Fase 3: pruebas y cobertura

### 4.1 Issues en las pruebas
- **The system clock should not be used in unit tests (`PrestamoTest`):**
  - `PrestamoTest` usa una fecha fija, `HOY = 2026-04-01`.
  - `ValidadorPrestamo.validar(prestamo, fechaActual)` y `validarFechaDesembolso(prestamo, fechaActual)` reciben la fecha como parámetro.
  - El controlador y el DAO deciden qué día es hoy, así que el modelo ya no depende del reloj del sistema.
- **Test assertions should include messages:**
  - Todas las aserciones de `PrestamoTest` y de las pruebas nuevas tienen mensaje.
  - El encargo atribuía este issue a `PrestamoDAO.java`, pero ese archivo no tiene aserciones. Se corrigió en las pruebas de préstamo.
- **Pruebas fallidas MP-04:** se aplicó la recomendación **R1** del informe y se alinearon los 2 mensajes esperados de `ClienteTest` con los que emite el código vigente.

### 4.2 Cobertura por clase (JaCoCo, líneas y ramas)

| Clase | Líneas | Ramas | Pruebas que se agregaron |
|---|---|---|---|
| `Cronograma` | 77/78 | 57/58 | Código y préstamo, totales (con importes nulos y cronograma vacío), cada dato inválido del préstamo, cada importe inválido de una cuota |
| `ItemCatalogo` | 13/13 | 4/4 | Suite nueva `ItemCatalogoTest`: getters, `equals`, `hashCode`, `toString` |
| `Usuario` | 47/47 | 24/24 | Getters y setters, ramas de `iniciarSesion`, `validarSesionAutorizada` (inactivo, sin analista, analista en blanco) |
| `Prestamo` | 56/56 | 14/14 | Plazo entero, decimal, nulo y fuera del rango `int`; estado; `toString` |
| `NombresPrestamo` | 13/13 | — | Getters y setters a través de `Prestamo.getNombres()` |
| `ValidadorPrestamo` | 112/112 | 82/82 | RN-08 (hoy, límite de 30 días, anterior, posterior, nula), plazo decimal |
| `ElegibilidadCliente` | 29/29 | 20/20 | (ya cubierta por las pruebas existentes) |
| `CalculadoraCuotaFrancesa` | 49/50 | 21/22 | TEM correcta, NaN y cero; cuota sin monto, con plazo decimal o cero, o que redondea a 0.00; interés |

**Las 2 líneas sin cubrir son verificaciones defensivas que no se pueden alcanzar:**
- `Cronograma`: «El saldo pendiente final no es cero». Si el total amortizado es igual al monto y los saldos son continuos, el saldo final siempre es cero.
- `CalculadoraCuotaFrancesa`: «denominador ≤ 0». Una TEM positiva hace que (1+TEM)^n sea mayor que 1.

Se conservaron como defensa en profundidad.

---

## 5. Buenas prácticas aplicadas (según el informe)

| Práctica | Hallazgo o recomendación del informe |
|---|---|
| SRP / alta cohesión: `Prestamo` dividido por responsabilidad | CS-01, SO-01, GR-04 |
| Extraer la calculadora de cuota francesa | R8 |
| Una sola implementación de la elegibilidad del cliente (`ElegibilidadCliente`), usada por el controlador y el DAO | GR-01, R9 (parcial) |
| Logging con `java.util.logging` en lugar de `System.err` | MP-07, R10 |
| Excepciones que conservan la causa original | MP-07 |
| Nombres de dominio en constantes en lugar de números mágicos | CS-03 (higiene) |
| Pruebas alineadas y build en verde antes de seguir refactorizando | MP-04, R1 («red de seguridad primero») |
| Modelo sin dependencia del reloj ni de la infraestructura | DD (modelo independiente de infraestructura) |
| Documentación de paquetes | MP-13 (documentación) |

---

## 6. Cambios de comportamiento y límites (para la sesión de preguntas)

1. **Correo y pasaporte:** se activó `UNICODE_CHARACTER_CLASS` sin cambiar qué valores se aceptan (pruebas de caracterización en `ClienteTest`).
2. **`PrestamoDAO` lanza `IllegalStateException`** con el mismo mensaje de la `SQLException`. Los controladores muestran los mismos mensajes que antes.
3. **SonarQube no se volvió a ejecutar en este entorno:** no hay servidor ni token disponibles. Para confirmar los issues cerrados, ejecute `.\escanear.ps1` con `SONAR_TOKEN`.
   - `escanear.ps1` ya incluye la suite `ItemCatalogoTest`.
   - El script apunta a `C:\Program Files\Apache NetBeans\jdk`, que no existe en este equipo. Aquí se compiló con `C:\Program Files\Java\jdk-23`.
4. **Fuera del alcance del encargo, se mantiene como estaba:**
   - Las demás clases siguen con 4 espacios y llaves al final de la línea: vistas, `ClienteController`, `CronogramaController`, `CatalogoDAO`, `UsuarioDAO`, `Usuario`, `TipoPrestamo` y otras.
   - `ClienteTest` todavía usa `LocalDate.now()`.
   - `CronogramaDAO` todavía relanza `SQLException`.
5. **Nombre del informe:** el encargo menciona `AnalisisDeCodigo_Completo.pdf`. El archivo adjunto es `Informe_Analisis_Codigo_sistema-prestamo.pdf`, que indica que el anterior describe una versión antigua. Se usó el adjunto.
