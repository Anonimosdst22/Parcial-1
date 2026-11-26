# Parqueadero ParkLibre

**Autor:** David Santiago Torres Quintero
**Motor de Base de Datos:** SQLite (`sqlite-jdbc`)  
**Interfaz Gráfica:** Java Swing  

Aplicación de escritorio en Java Swing + JDBC (SQLite) para gestionar el ingreso, salida, lavado y cobro de vehículos (carros, motos y bicicletas) de un parqueadero.

## Requisitos
- JDK 17 o superior.
- Driver SQLite JDBC (`lib/sqlite-jdbc-3.54.1.0.jar`, incluido en el repositorio).

## Ejecución
1. Abrir la carpeta del proyecto en Visual Studio Code (con *Extension Pack for Java*) o en cualquier IDE de Java (IntelliJ, NetBeans, Eclipse) asegurando que `src` esté configurada como carpeta fuente y `lib/sqlite-jdbc-3.54.1.0.jar` en el classpath.
2. Ejecutar la clase `Main.java` ubicada en `src/Main.java`.
3. Al iniciar se crea automáticamente el archivo `parklibre.db` y la tabla `vehiculo` si no existen.

## Estructura del Proyecto
```text
├── lib/
│   └── sqlite-jdbc-3.54.1.0.jar
└── src/
    ├── Main.java
    ├── modelo/          Vehiculo (abstracta), Carro, Moto, Bicicleta, Lavable, TipoVehiculo
    ├── excepciones/     IdentificadorInvalidoException, SalidaInvalidaException, VehiculoYaDentroException
    ├── patron/          VehiculoFactory (Factory Method)
    ├── persistencia/    ConexionDB, VehiculoDAO
    └── vista/           VentanaPrincipal
```

## Diseño y Arquitectura
- **POO:** `Vehiculo` define `calcularCobro()` abstracto; cada subclase aplica su tarifa. No se usa `instanceof` ni `switch` sobre el tipo.
- **Interface `Lavable`:** implementada únicamente por `Carro` y `Moto`.
- **Factory Method:** `VehiculoFactory` es la única clase que instancia `Carro`, `Moto` o `Bicicleta`, tanto al registrar desde la ventana como al reconstruir desde SQLite.
- **Persistencia:** CRUD completo con JDBC y dos consultas de negocio (vehículos dentro y recaudo por tipo en un día).
- **Vista:** sin SQL ni reglas de negocio; todas las excepciones se capturan y muestran con `JOptionPane` sin cerrar la aplicación.

## Tarifas y Reglas
Toda fracción de hora cuenta como hora completa.

| Tipo | Formato | Tarifa | Máximo por bloque de 24 h | Lavado |
| :--- | :--- | :--- | :--- | :--- |
| **Carro** | `ABC123` | $3.000/h | $25.000 | $15.000 |
| **Moto** | `XYZ12D` | $1.500/h | $12.000 | $8.000 |
| **Bicicleta** | `BIC-0042` | 30 min gratis, luego $500/h desde el ingreso | Sin máximo | No aplica |

- **Estadías de más de 24 h:** cada bloque completo de 24 h se cobra al máximo, más las horas restantes por tarifa/hora (sin superar el máximo).
- **Total a pagar:** parqueo + lavado (si se solicitó).

## Casos de Prueba

### Cobros

| # | Tipo | Identificador | Ingreso | Salida | Lavado | Cobro esperado |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | Carro | `ABC123` | 2026-11-26 08:00 | 2026-11-26 10:10 | No | $9.000 |
| 2 | Carro | `ABC123` | 2026-11-26 08:00 | 2026-11-26 10:10 | Sí | $24.000 |
| 3 | Carro | `DEF456` | 2026-11-26 08:00 | 2026-11-26 18:00 | No | $25.000 (tope) |
| 4 | Carro | `GHI789` | 2026-11-25 08:00 | 2026-11-26 10:00 | Sí | $46.000 (25.000 + 2 h × 3.000 + 15.000) |
| 5 | Carro | `JKL012` | 2026-11-24 08:00 | 2026-11-26 10:01 | No | $56.000 (2 bloques + 2 h) |
| 6 | Moto | `XYZ12D` | 2026-11-26 08:00 | 2026-11-26 09:01 | No | $3.000 |
| 7 | Moto | `XYZ12D` | 2026-11-26 08:00 | 2026-11-26 09:01 | Sí | $11.000 |
| 8 | Moto | `ABC34E` | 2026-11-26 08:00 | 2026-11-26 17:00 | No | $12.000 (tope) |
| 9 | Moto | `MNO56P` | 2026-11-25 08:00 | 2026-11-26 09:00 | No | $13.500 (12.000 + 1 h × 1.500) |
| 10 | Bicicleta | `BIC-0042` | 2026-11-26 08:00 | 2026-11-26 08:30 | — | $0 |
| 11 | Bicicleta | `BIC-0042` | 2026-11-26 08:00 | 2026-11-26 08:31 | — | $500 |
| 12 | Bicicleta | `BIC-0100` | 2026-11-26 08:00 | 2026-11-26 10:30 | — | $1.500 |
| 13 | Bicicleta | `BIC-0200` | 2026-11-25 08:00 | 2026-11-26 14:00 | — | $15.000 (30 h, sin máximo) |

### Excepciones

| # | Acción | Resultado esperado |
| :--- | :--- | :--- |
| 14 | Carro con identificador `AB1234` | `IdentificadorInvalidoException` |
| 15 | Moto con identificador `ABC123` | `IdentificadorInvalidoException` |
| 16 | Bicicleta con identificador `BIC-42` | `IdentificadorInvalidoException` |
| 17 | Salida igual o anterior al ingreso | `SalidaInvalidaException` |
| 18 | Registrar `ABC123` sin salida y volver a registrarlo | `VehiculoYaDentroException` |

### Consultas de Negocio
- **Vehículos dentro:** registrar varios vehículos sin salida; la consulta lista solo esos, con tipo y hora de ingreso.
- **Recaudo por tipo en un día:** con los casos 1, 3, 6, 10 y 11 salidos el `2026-11-26`, el recaudo es Carro `$34.000`, Moto `$3.000`, Bicicleta `$500`, total `$37.500`.

### Interfaz Gráfica
- Seleccionar Carro o Moto habilita el checkbox de lavado.
- Seleccionar Bicicleta deshabilita y desmarca el checkbox.
- Eliminar solicita confirmación con `JOptionPane.showConfirmDialog`.
