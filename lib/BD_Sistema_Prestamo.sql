USE master;
GO
IF DB_ID('BDGestionCliente') IS NOT NULL
BEGIN
    ALTER DATABASE BDGestionCliente SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE BDGestionCliente;
END
GO

EXEC xp_create_subdir 'C:\Datos\GestionCliente';
GO
EXEC xp_create_subdir 'C:\Bases\GestionCliente';
GO

CREATE DATABASE BDGestionCliente
	ON PRIMARY
	(Name = 'GestionClienteData01', Filename = 'C:\Bases\GestionCliente\GestionClienteData01.mdf',
	 SIZE = 20MB, MaxSize = 10GB, FILEGROWTH = 100MB),

	Filegroup Privacidad
	(Name = 'GestionClientePrivacidad01', Filename = 'C:\Datos\GestionCliente\GestionClientePrivacidad01.ndf',
	 SIZE = 50MB, MaxSize = unlimited, FILEGROWTH = 200MB),

	Filegroup Registros
	(Name = 'GestionClienteRegistros01', Filename = 'C:\Bases\GestionCliente\GestionClienteRegistros01.ndf',
	 SIZE = 50MB, MaxSize = unlimited, FILEGROWTH = 200MB)

	LOG ON
	(Name = 'GestionClienteLog01', Filename = 'C:\Bases\GestionCliente\GestionClienteLog01.ldf',
	 SIZE = 100MB, MaxSize = unlimited, FILEGROWTH = 200MB);
GO

USE BDGestionCliente;
GO

CREATE SCHEMA Seguridad;
GO
CREATE SCHEMA Personal;
GO
CREATE SCHEMA Cliente;
GO
CREATE SCHEMA Prestamo;
GO
CREATE SCHEMA Cronograma;
GO

CREATE TABLE Personal.Analistas
(
    AnalistasCodigo     NCHAR(4) NOT NULL,
    AnalistasApellidos  NVARCHAR(100) NOT NULL,
    AnalistasNombres    NVARCHAR(100) NOT NULL,

    CONSTRAINT AnalistasCodigoPK PRIMARY KEY (AnalistasCodigo)
)
ON Privacidad;
GO

CREATE TABLE Seguridad.Usuarios
(
    UsuariosCodigo       NCHAR(4) NOT NULL,
    UsuariosNombre       NVARCHAR(50) NOT NULL,
    UsuariosContrasenia  VARCHAR(100) NOT NULL,
    UsuariosEstado       NCHAR(1) NOT NULL CONSTRAINT UsuariosEstadoDF DEFAULT 'A',
    AnalistasCodigo      NCHAR(4) NOT NULL,

    CONSTRAINT UsuariosPK PRIMARY KEY (UsuariosCodigo),
    CONSTRAINT UsuariosNombreUQ UNIQUE (UsuariosNombre),
    CONSTRAINT UsuariosEstadoCK CHECK (UsuariosEstado IN ('A', 'I')),
    CONSTRAINT UsuariosAnalistasFK FOREIGN KEY (AnalistasCodigo)
        REFERENCES Personal.Analistas(AnalistasCodigo)
)
ON Privacidad;
GO

CREATE TABLE Cliente.TiposDocumento
(
    TiposDocumentoCodigo   NCHAR(4) NOT NULL,
    TiposDocumentoNombre   NVARCHAR(30) NOT NULL,

    CONSTRAINT TiposDocumentoPK PRIMARY KEY (TiposDocumentoCodigo),
    CONSTRAINT TiposDocumentoNombreUQ UNIQUE (TiposDocumentoNombre)
)
ON Registros;
GO

CREATE TABLE Cliente.EstadosCiviles
(
    EstadosCivilesCodigo NCHAR(4) NOT NULL,
    EstadosCivilesNombre NVARCHAR(30) NOT NULL,

    CONSTRAINT EstadosCivilesPK PRIMARY KEY (EstadosCivilesCodigo),
    CONSTRAINT EstadosCivilesNombreUQ UNIQUE (EstadosCivilesNombre)
)
ON Registros;
GO

CREATE TABLE Cliente.Clientes
(
    ClientesCodigo                  NCHAR(4) NOT NULL,
    TiposDocumentoCodigo            NCHAR(4) NOT NULL,
    ClientesNumeroDocumento         NVARCHAR(12) NOT NULL,
    ClientesApellidos               NVARCHAR(100) NOT NULL,
    ClientesNombres                 NVARCHAR(100) NOT NULL,
    ClientesFechaNacimiento         DATE NOT NULL,
    EstadosCivilesCodigo            NCHAR(4) NOT NULL,
    ClientesDireccion               NVARCHAR(150) NOT NULL,
    ClientesTelefono                NCHAR(9) NOT NULL,
    ClientesCorreo                  NVARCHAR(100) NOT NULL,
    ClientesCondicionLaboral        NVARCHAR(50) NOT NULL,
    ClientesNivelIngresos           DECIMAL(18,2) NOT NULL,
    ClientesNombreConyuge           NVARCHAR(200) NULL,
    ClientesReferenciasPersonales   NVARCHAR(255) NULL,
    ClientesObservaciones           NVARCHAR(255) NULL,
    ClientesEstado                  NCHAR(1) NOT NULL CONSTRAINT ClientesEstadoDF DEFAULT 'A',

    CONSTRAINT ClientesPK PRIMARY KEY (ClientesCodigo),
    CONSTRAINT ClientesTiposDocumentoFK FOREIGN KEY (TiposDocumentoCodigo)
        REFERENCES Cliente.TiposDocumento(TiposDocumentoCodigo),
    CONSTRAINT ClientesEstadosCivilesFK FOREIGN KEY (EstadosCivilesCodigo)
        REFERENCES Cliente.EstadosCiviles(EstadosCivilesCodigo),
    CONSTRAINT ClientesDocumentoUQ UNIQUE (ClientesNumeroDocumento),
    CONSTRAINT ClientesEstadoCK CHECK (ClientesEstado IN ('A', 'I')),
    CONSTRAINT ClientesNivelIngresosCK CHECK (ClientesNivelIngresos >= 0)
)
ON Privacidad;
GO

CREATE TABLE Prestamo.TiposPrestamo
(
    TiposPrestamoCodigo       NCHAR(4) NOT NULL,
    TiposPrestamoNombre       NVARCHAR(50) NOT NULL,
    TiposPrestamoPlazoMinimo  INT NOT NULL,
    TiposPrestamoPlazoMaximo  INT NOT NULL,
    TiposPrestamoTasaMinima   DECIMAL(6,4) NOT NULL,
    TiposPrestamoTasaMaxima   DECIMAL(6,4) NOT NULL,

    CONSTRAINT TiposPrestamoPK PRIMARY KEY (TiposPrestamoCodigo),
    CONSTRAINT TiposPrestamoNombreUQ UNIQUE (TiposPrestamoNombre),
    CONSTRAINT TiposPrestamoPlazoCK CHECK
        (TiposPrestamoPlazoMinimo > 0
         AND TiposPrestamoPlazoMaximo >= TiposPrestamoPlazoMinimo),
    CONSTRAINT TiposPrestamoTasaCK CHECK
        (TiposPrestamoTasaMinima > 0
         AND TiposPrestamoTasaMaxima >= TiposPrestamoTasaMinima)
)
ON Registros;
GO

CREATE TABLE Prestamo.ModalidadesPago
(
    ModalidadesPagoCodigo  NCHAR(4) NOT NULL,
    ModalidadesPagoNombre  NVARCHAR(30) NOT NULL,

    CONSTRAINT ModalidadesPagoPK PRIMARY KEY (ModalidadesPagoCodigo),
    CONSTRAINT ModalidadesPagoNombreUQ UNIQUE (ModalidadesPagoNombre)
)
ON Registros;
GO

CREATE TABLE Prestamo.Monedas
(
    MonedasCodigo   NCHAR(4) NOT NULL,
    MonedasNombre   NVARCHAR(30) NOT NULL,
    MonedasSimbolo  NVARCHAR(3) NOT NULL,

    CONSTRAINT MonedasPK PRIMARY KEY (MonedasCodigo),
    CONSTRAINT MonedasNombreUQ UNIQUE (MonedasNombre)
)
ON Registros;
GO

CREATE TABLE Prestamo.EstadosPrestamo
(
    EstadosPrestamoCodigo  NCHAR(4) NOT NULL,
    EstadosPrestamoNombre  NVARCHAR(30) NOT NULL,

    CONSTRAINT EstadosPrestamoPK PRIMARY KEY (EstadosPrestamoCodigo),
    CONSTRAINT EstadosPrestamoNombreUQ UNIQUE (EstadosPrestamoNombre)
)
ON Registros;
GO

CREATE TABLE Prestamo.Garantias
(
    GarantiasCodigo       NCHAR(4) NOT NULL,
    GarantiasDescripcion  NVARCHAR(150) NOT NULL,

    CONSTRAINT GarantiasPK PRIMARY KEY (GarantiasCodigo)
)
ON Registros;
GO

CREATE TABLE Prestamo.PoliticaCredito
(
    PoliticaCreditoCodigo       NCHAR(4) NOT NULL,
    TiposPrestamoCodigo         NCHAR(4) NOT NULL,
    PoliticaCreditoMontoMinimo  DECIMAL(18,2) NOT NULL,
    PoliticaCreditoMontoMaximo  DECIMAL(18,2) NOT NULL,

    CONSTRAINT PoliticaCreditoPK PRIMARY KEY (PoliticaCreditoCodigo),
    CONSTRAINT PoliticaCreditoTiposPrestamoFK
        FOREIGN KEY (TiposPrestamoCodigo)
        REFERENCES Prestamo.TiposPrestamo(TiposPrestamoCodigo),
    CONSTRAINT PoliticaCreditoTiposPrestamoUQ UNIQUE (TiposPrestamoCodigo),
    CONSTRAINT PoliticaCreditoMontoCK CHECK
        (PoliticaCreditoMontoMinimo > 0
         AND PoliticaCreditoMontoMaximo >= PoliticaCreditoMontoMinimo)
)
ON Registros;
GO

CREATE TABLE Prestamo.Prestamos
(
    PrestamosCodigo              NCHAR(6) NOT NULL,
    ClientesCodigo               NCHAR(4) NOT NULL,
    TiposPrestamoCodigo          NCHAR(4) NOT NULL,
    PrestamosMontoSolicitado     DECIMAL(18,2) NULL,
    PrestamosPlazoCuotas         DECIMAL(10,2) NULL,
    PrestamosTEA                 DECIMAL(6,4) NULL,
    ModalidadesPagoCodigo        NCHAR(4) NOT NULL,
    PrestamosFechaDesembolso     DATE NULL,
    MonedasCodigo                NCHAR(4) NOT NULL,
    GarantiasCodigo              NCHAR(4) NULL,
    PrestamosObservaciones       NVARCHAR(255) NULL,
    PrestamosDescripcionDestino  NVARCHAR(255) NULL,
    EstadosPrestamoCodigo        NCHAR(4) NOT NULL,

    CONSTRAINT PrestamosPK PRIMARY KEY (PrestamosCodigo),
    CONSTRAINT PrestamosClientesFK FOREIGN KEY (ClientesCodigo)
        REFERENCES Cliente.Clientes(ClientesCodigo),
    CONSTRAINT PrestamosTiposPrestamoFK FOREIGN KEY (TiposPrestamoCodigo)
        REFERENCES Prestamo.TiposPrestamo(TiposPrestamoCodigo),
    CONSTRAINT PrestamosModalidadesPagoFK FOREIGN KEY (ModalidadesPagoCodigo)
        REFERENCES Prestamo.ModalidadesPago(ModalidadesPagoCodigo),
    CONSTRAINT PrestamosMonedasFK FOREIGN KEY (MonedasCodigo)
        REFERENCES Prestamo.Monedas(MonedasCodigo),
    CONSTRAINT PrestamosGarantiasFK FOREIGN KEY (GarantiasCodigo)
        REFERENCES Prestamo.Garantias(GarantiasCodigo),
    CONSTRAINT PrestamosEstadosPrestamoFK FOREIGN KEY (EstadosPrestamoCodigo)
        REFERENCES Prestamo.EstadosPrestamo(EstadosPrestamoCodigo),
    CONSTRAINT PrestamosMontoCK CHECK (PrestamosMontoSolicitado > 0),
    CONSTRAINT PrestamosPlazoCK CHECK (PrestamosPlazoCuotas > 0),
    CONSTRAINT PrestamosTEACK CHECK (PrestamosTEA > 0)
)
ON Registros;
GO

CREATE OR ALTER TRIGGER Prestamo.trg_Prestamos_ValidarHU02
ON Prestamo.Prestamos
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF EXISTS (
        SELECT 1
        FROM inserted AS i
        LEFT JOIN Cliente.Clientes AS c ON c.ClientesCodigo = i.ClientesCodigo
        WHERE c.ClientesCodigo IS NULL OR c.ClientesEstado <> 'A'
    )
        THROW 51001, 'HU-02 RN01: el cliente debe estar registrado y activo.', 1;

    IF EXISTS (
        SELECT 1
        FROM inserted AS i
        LEFT JOIN Prestamo.TiposPrestamo AS t ON t.TiposPrestamoCodigo = i.TiposPrestamoCodigo
        LEFT JOIN Prestamo.PoliticaCredito AS pc ON pc.TiposPrestamoCodigo = i.TiposPrestamoCodigo
        WHERE t.TiposPrestamoCodigo IS NULL
           OR pc.TiposPrestamoCodigo IS NULL
           OR i.PrestamosMontoSolicitado < pc.PoliticaCreditoMontoMinimo
           OR i.PrestamosMontoSolicitado > pc.PoliticaCreditoMontoMaximo
    )
        THROW 51002, 'HU-02 RN04: el monto está fuera de los límites crediticios.', 1;

    IF EXISTS (
        SELECT 1
        FROM inserted AS i
        INNER JOIN Prestamo.TiposPrestamo AS t ON t.TiposPrestamoCodigo = i.TiposPrestamoCodigo
        WHERE i.PrestamosPlazoCuotas < t.TiposPrestamoPlazoMinimo
           OR i.PrestamosPlazoCuotas > t.TiposPrestamoPlazoMaximo
           OR i.PrestamosTEA < t.TiposPrestamoTasaMinima
           OR i.PrestamosTEA > t.TiposPrestamoTasaMaxima
    )
        THROW 51003, 'HU-02 RN05: el plazo o la TEA no cumplen las condiciones del tipo.', 1;

    IF EXISTS (
        SELECT 1
        FROM inserted AS i
        INNER JOIN Prestamo.Prestamos AS p
            ON p.ClientesCodigo = i.ClientesCodigo
           AND p.PrestamosCodigo <> i.PrestamosCodigo
        INNER JOIN Prestamo.EstadosPrestamo AS e
            ON e.EstadosPrestamoCodigo = p.EstadosPrestamoCodigo
        WHERE e.EstadosPrestamoNombre IN (N'Moroso', N'Incumplimiento')
    )
        THROW 51004, 'HU-02 RN06: el cliente tiene un préstamo moroso o en incumplimiento.', 1;
END;
GO

CREATE TABLE Cronograma.Cronogramas
(
    CronogramasCodigo  NCHAR(6) NOT NULL,
    PrestamosCodigo    NCHAR(6) NOT NULL,

    CONSTRAINT CronogramasPK PRIMARY KEY (CronogramasCodigo),
    CONSTRAINT CronogramasPrestamosFK FOREIGN KEY (PrestamosCodigo)
        REFERENCES Prestamo.Prestamos(PrestamosCodigo),
    CONSTRAINT CronogramasPrestamosUQ UNIQUE (PrestamosCodigo)
)
ON Registros;
GO

CREATE TABLE Cronograma.DetalleCronograma
(
    DetalleCronogramaCodigo  NCHAR(8) NOT NULL,
    CronogramasCodigo        NCHAR(6) NOT NULL,
    DetalleNumeroCuota       INT NOT NULL,
    DetalleFechaVencimiento  DATE NOT NULL,
    DetalleSaldoAnterior     DECIMAL(18,2) NOT NULL,
    DetalleInteres           DECIMAL(18,2) NOT NULL,
    DetalleAmortizacion      DECIMAL(18,2) NOT NULL,
    DetalleCuota             DECIMAL(18,2) NOT NULL,
    DetalleSaldoPendiente    DECIMAL(18,2) NOT NULL,

    CONSTRAINT DetalleCronogramaPK PRIMARY KEY (DetalleCronogramaCodigo),
    CONSTRAINT DetalleCronogramaCronogramasFK FOREIGN KEY (CronogramasCodigo)
        REFERENCES Cronograma.Cronogramas(CronogramasCodigo),
    CONSTRAINT DetalleCronogramaNumeroUQ UNIQUE (CronogramasCodigo, DetalleNumeroCuota),
    CONSTRAINT DetalleCronogramaNumeroCK CHECK (DetalleNumeroCuota > 0),
    CONSTRAINT DetalleCronogramaMontosCK CHECK
        (DetalleSaldoAnterior >= 0
         AND DetalleInteres >= 0
         AND DetalleAmortizacion >= 0
         AND DetalleCuota >= 0
         AND DetalleSaldoPendiente >= 0)
)
ON Registros;
GO

CREATE PROCEDURE Cliente.sp_Cliente_Listar
    @ClientesCodigo NCHAR(4)      = NULL,
    @Busqueda       NVARCHAR(100) = NULL
AS
BEGIN
    SET NOCOUNT ON;

    SELECT
        c.ClientesCodigo,
        c.TiposDocumentoCodigo,
        td.TiposDocumentoNombre,
        c.ClientesNumeroDocumento,
        c.ClientesApellidos,
        c.ClientesNombres,
        c.ClientesFechaNacimiento,
        c.EstadosCivilesCodigo,
        ec.EstadosCivilesNombre,
        c.ClientesDireccion,
        c.ClientesTelefono,
        c.ClientesCorreo,
        c.ClientesCondicionLaboral,
        c.ClientesNivelIngresos,
        c.ClientesNombreConyuge,
        c.ClientesReferenciasPersonales,
        c.ClientesObservaciones,
        c.ClientesEstado
    FROM Cliente.Clientes AS c
    INNER JOIN Cliente.TiposDocumento AS td
        ON td.TiposDocumentoCodigo = c.TiposDocumentoCodigo
    INNER JOIN Cliente.EstadosCiviles AS ec
        ON ec.EstadosCivilesCodigo = c.EstadosCivilesCodigo
    WHERE (@ClientesCodigo IS NULL OR c.ClientesCodigo = @ClientesCodigo)
      AND (@Busqueda IS NULL
           OR c.ClientesNumeroDocumento LIKE N'%' + @Busqueda + N'%'
           OR c.ClientesApellidos       LIKE N'%' + @Busqueda + N'%'
           OR c.ClientesNombres         LIKE N'%' + @Busqueda + N'%')
    ORDER BY c.ClientesCodigo;
END
GO

CREATE PROCEDURE Cliente.sp_Cliente_Registrar
    @TiposDocumentoCodigo        NCHAR(4),
    @NumeroDocumento             NVARCHAR(12),
    @Apellidos                   NVARCHAR(100),
    @Nombres                     NVARCHAR(100),
    @FechaNacimiento             DATE,
    @EstadosCivilesCodigo        NCHAR(4),
    @Direccion                   NVARCHAR(150),
    @Telefono                    NCHAR(9),
    @Correo                      NVARCHAR(100),
    @CondicionLaboral            NVARCHAR(50),
    @NivelIngresos               DECIMAL(18,2),
    @NombreConyuge               NVARCHAR(200) = NULL,
    @ReferenciasPersonales       NVARCHAR(255) = NULL,
    @Observaciones               NVARCHAR(255) = NULL,
    @ClientesCodigo              NCHAR(4) OUTPUT
AS
BEGIN
    SET NOCOUNT ON;

    DECLARE @Siguiente INT;

    SELECT @Siguiente = ISNULL(MAX(CAST(SUBSTRING(ClientesCodigo, 3, 2) AS INT)), 0) + 1
    FROM Cliente.Clientes;

    SET @ClientesCodigo = N'CL' + RIGHT(N'00' + CAST(@Siguiente AS NVARCHAR(3)), 2);

    INSERT INTO Cliente.Clientes
        (ClientesCodigo, TiposDocumentoCodigo, ClientesNumeroDocumento,
         ClientesApellidos, ClientesNombres, ClientesFechaNacimiento,
         EstadosCivilesCodigo, ClientesDireccion, ClientesTelefono,
         ClientesCorreo, ClientesCondicionLaboral, ClientesNivelIngresos,
         ClientesNombreConyuge, ClientesReferenciasPersonales,
         ClientesObservaciones)
    VALUES
        (@ClientesCodigo, @TiposDocumentoCodigo, @NumeroDocumento,
         @Apellidos, @Nombres, @FechaNacimiento,
         @EstadosCivilesCodigo, @Direccion, @Telefono,
         @Correo, @CondicionLaboral, @NivelIngresos,
         @NombreConyuge, @ReferenciasPersonales,
         @Observaciones);
END
GO

CREATE PROCEDURE Cliente.sp_Cliente_Actualizar
    @ClientesCodigo              NCHAR(4),
    @TiposDocumentoCodigo        NCHAR(4),
    @NumeroDocumento             NVARCHAR(12),
    @Apellidos                   NVARCHAR(100),
    @Nombres                     NVARCHAR(100),
    @FechaNacimiento             DATE,
    @EstadosCivilesCodigo        NCHAR(4),
    @Direccion                   NVARCHAR(150),
    @Telefono                    NCHAR(9),
    @Correo                      NVARCHAR(100),
    @CondicionLaboral            NVARCHAR(50),
    @NivelIngresos               DECIMAL(18,2),
    @NombreConyuge               NVARCHAR(200) = NULL,
    @ReferenciasPersonales       NVARCHAR(255) = NULL,
    @Observaciones               NVARCHAR(255) = NULL
AS
BEGIN
    SET NOCOUNT ON;

    UPDATE Cliente.Clientes
    SET TiposDocumentoCodigo          = @TiposDocumentoCodigo,
        ClientesNumeroDocumento       = @NumeroDocumento,
        ClientesApellidos             = @Apellidos,
        ClientesNombres               = @Nombres,
        ClientesFechaNacimiento       = @FechaNacimiento,
        EstadosCivilesCodigo          = @EstadosCivilesCodigo,
        ClientesDireccion             = @Direccion,
        ClientesTelefono              = @Telefono,
        ClientesCorreo                = @Correo,
        ClientesCondicionLaboral      = @CondicionLaboral,
        ClientesNivelIngresos         = @NivelIngresos,
        ClientesNombreConyuge         = @NombreConyuge,
        ClientesReferenciasPersonales = @ReferenciasPersonales,
        ClientesObservaciones         = @Observaciones
    WHERE ClientesCodigo = @ClientesCodigo;
END
GO

CREATE PROCEDURE Cliente.sp_Cliente_Desactivar
    @ClientesCodigo NCHAR(4)
AS
BEGIN
    SET NOCOUNT ON;

    UPDATE Cliente.Clientes
    SET ClientesEstado = N'I'
    WHERE ClientesCodigo = @ClientesCodigo;
END
GO

INSERT INTO Personal.Analistas
    (AnalistasCodigo, AnalistasApellidos, AnalistasNombres)
VALUES
    ('AN01', N'Acosta Plasencia', N'Naylin Atenas'),
    ('AN02', N'Chuquipoma Medina', N'Sthefany Darley'),
    ('AN03', N'Mantilla Sánchez', N'Elsa Lucía');
GO

INSERT INTO Seguridad.Usuarios
    (UsuariosCodigo, UsuariosNombre, UsuariosContrasenia, AnalistasCodigo)
VALUES
    ('U001', N'nacosta', '$2a$10$khbcoa1Z6hxKHpS.TepVle8dU6XFVhuLGPW2XQSQZ09VFQy6zIOM6', 'AN01'),
    ('U002', N'schuquipoma', '$2a$10$C.49G8M5dkLlctpapM19iOkk.b.qG/OMfqcw2oz0Gr30peakbhFMm', 'AN02'),
    ('U003', N'emantilla', '$2a$10$O4WFF4UhjimWyqam79ocVugJupGhyCNH3vob.ENvmH00cY0gm5xkO', 'AN03');
GO

INSERT INTO Cliente.TiposDocumento
    (TiposDocumentoCodigo, TiposDocumentoNombre)
VALUES
    ('TD01', N'DNI'),
    ('TD02', N'Pasaporte'),
    ('TD03', N'Carnet de Extranjería');
GO

INSERT INTO Cliente.EstadosCiviles
    (EstadosCivilesCodigo, EstadosCivilesNombre)
VALUES
    ('EC01', N'Soltero(a)'),
    ('EC02', N'Casado(a)'),
    ('EC03', N'Divorciado(a)'),
    ('EC04', N'Viudo(a)'),
    ('EC05', N'Conviviente');
GO

/* =====================================================================
   DATOS DE PRUEBA - HU-01 Gestionar Cliente, HU-02 Registrar Préstamo,
   HU-03 Generar Cronograma de Pagos
   Clientes: 18 registros | Préstamos: 16 registros
   Nota: los DNI 74859621, 74859622 y 74859625 NO se cargan porque los
   casos CP02, CP05 y CP07 de HU-01 prueban justamente que no existan.
   ===================================================================== */
INSERT INTO Cliente.Clientes
    (ClientesCodigo, TiposDocumentoCodigo, ClientesNumeroDocumento,
     ClientesApellidos, ClientesNombres, ClientesFechaNacimiento,
     EstadosCivilesCodigo, ClientesDireccion, ClientesTelefono,
     ClientesCorreo, ClientesCondicionLaboral, ClientesNivelIngresos,
     ClientesNombreConyuge, ClientesReferenciasPersonales)
VALUES
    ('CL01', 'TD01', N'45871236', N'Ramírez Torres', N'Juan Carlos', '1985-06-15',
     'EC02', N'Av. Perú 123, Trujillo', '987654321', N'jramirez@example.com', N'Dependiente', 2500.00,
     N'Rosa Elena Flores Díaz', N'Pedro Ramírez Sosa, Carla Torres Vega'),

    ('CL02', 'TD01', N'72943815', N'Gómez López', N'María Fernanda', '1987-08-20',
     'EC01', N'Calle Lima 456, Trujillo', '912345678', N'mgomez@example.com', N'Independiente', 1800.00,
     NULL, N'Luis Gómez Peña'),

    ('CL03', 'TD03', N'000234567', N'Torres Morales', N'José Miguel', '1992-04-30',
     'EC01', N'Av. América Sur 100, Trujillo', '965832147', N'jtorres@example.com', N'Desempleado', 1500.00,
     NULL, NULL),

    ('CL04', 'TD01', N'73928501', N'Sánchez Reyes', N'Ana Lucía', '1990-07-23',
     'EC02', N'Urb. Las Palmas, Trujillo', '976341289', N'asanchez@example.com', N'Independiente', 2100.00,
     N'Miguel Ángel Ortiz Salas', N'Jorge Sánchez Vidal'),

    ('CL05', 'TD01', N'60391842', N'Vásquez Quispe', N'Luis Alberto', '1989-03-11',
     'EC05', N'Jr. Zela 789, Trujillo', '934561278', N'lvasquez@example.com', N'Dependiente', 3200.00,
     NULL, N'Mónica Quispe Ruiz'),

    ('CL06', 'TD01', N'48912034', N'Ejemplo', N'Cliente', '1990-05-10',
     'EC01', N'Av. España 540, Trujillo', '987123456', N'cliente.ejemplo@example.com', N'Dependiente', 3000.00,
     NULL, N'Cliente oficial del Anexo de la HU'),

    ('CL07', 'TD01', N'70452981', N'Medina Saldaña', N'Claudia Cecilia', '1993-08-09',
     'EC01', N'Calle Independencia 305, Trujillo', '948732156', N'cmedina@example.com', N'Independiente', 2900.00,
     NULL, NULL),

    ('CL08', 'TD01', N'75648392', N'Salazar Villanueva', N'Diana Carolina', '1994-02-28',
     'EC01', N'Urb. Primavera 310, Trujillo', '923456781', N'dsalazar@example.com', N'Independiente', 2800.00,
     NULL, N'Elena Villanueva'),

    ('CL09', 'TD02', N'P9823412', N'Rojas Castillo', N'Fernando José', '1986-09-05',
     'EC03', N'Av. Húsares de Junín 412, Trujillo', '956781234', N'frojas@example.com', N'Dependiente', 4200.00,
     NULL, N'Mario Rojas'),

    ('CL10', 'TD01', N'76123984', N'Chávez Díaz', N'Valeria Sofía', '1996-12-19',
     'EC05', N'Urb. San Andrés 145, Trujillo', '918273645', N'vchavez@example.com', N'Independiente', 2400.00,
     NULL, N'Patricia Díaz'),

    ('CL11', 'TD01', N'43218765', N'Luque Sánchez', N'Víctor Fernando', '1984-09-12',
     'EC01', N'Av. Fátima 215, Trujillo', '956123478', N'vluque@example.com', N'Dependiente', 4500.00,
     NULL, NULL),

    ('CL12', 'TD01', N'41876532', N'Sánchez Ulloa', N'Elsa Janet', '1990-04-03',
     'EC01', N'Jr. Gamarra 678, Trujillo', '934218765', N'esanchez@example.com', N'Independiente', 2600.00,
     NULL, NULL),

    ('CL13', 'TD01', N'40963287', N'Torres Villanueva', N'Marcelino', '1987-11-25',
     'EC05', N'Urb. El Golf 120, Trujillo', '967345128', N'mtorres@example.com', N'Dependiente', 3100.00,
     NULL, NULL),

    ('CL14', 'TD01', N'47381920', N'Mendoza Torres', N'Edwin Raúl', '1982-02-17',
     'EC01', N'Av. Mansiche 940, Trujillo', '921456387', N'emendoza@example.com', N'Dependiente', 5200.00,
     NULL, NULL),

    ('CL15', 'TD01', N'74859620', N'Ruiz López', N'Ana María', '1991-03-18',
     'EC01', N'Jr. Pizarro 345, Trujillo', '954321876', N'aruiz@example.com', N'Dependiente', 2300.00,
     NULL, NULL),

    ('CL16', 'TD01', N'74859623', N'Huamán Cabrera', N'Pedro Antonio', '1986-07-30',
     'EC01', N'Av. Víctor Larco 1120, Trujillo', '972458136', N'phuaman@example.com', N'Dependiente', 3400.00,
     NULL, NULL),

    ('CL17', 'TD01', N'74859624', N'Ledesma Ortiz', N'Karen Milagros', '1995-01-14',
     'EC01', N'Urb. Santa María 215, Trujillo', '913578246', N'kledesma@example.com', N'Independiente', 2200.00,
     NULL, NULL),

    ('CL18', 'TD01', N'71829304', N'Mendoza Paredes', N'Carlos Eduardo', '1988-11-14',
     'EC02', N'Av. Larco 820, Trujillo', '945612378', N'cmendoza@example.com', N'Dependiente', 3500.00,
     N'Lucía Vargas Ríos', N'Roberto Mendoza');
GO

INSERT INTO Prestamo.TiposPrestamo
    (TiposPrestamoCodigo, TiposPrestamoNombre,
     TiposPrestamoPlazoMinimo, TiposPrestamoPlazoMaximo,
     TiposPrestamoTasaMinima, TiposPrestamoTasaMaxima)
VALUES
    ('TP01', N'Préstamo Personal',     3,  36, 0.1500, 0.4500),
    ('TP02', N'Préstamo Vehicular',   12,  60, 0.1000, 0.3000),
    ('TP03', N'Préstamo Hipotecario', 60, 240, 0.0800, 0.2000),
    ('TP04', N'Préstamo Negocio',      6,  48, 0.1200, 0.3500);
GO

INSERT INTO Prestamo.ModalidadesPago (ModalidadesPagoCodigo, ModalidadesPagoNombre)
VALUES ('MP01', N'Mensual');
GO

INSERT INTO Prestamo.Monedas (MonedasCodigo, MonedasNombre, MonedasSimbolo)
VALUES ('MO01', N'Sol peruano', N'S/');
GO

INSERT INTO Prestamo.EstadosPrestamo (EstadosPrestamoCodigo, EstadosPrestamoNombre)
VALUES
    ('EP01', N'Vigente'),
    ('EP02', N'Moroso'),
    ('EP03', N'Incumplimiento'),
    ('EP04', N'En evaluación'),
    ('EP05', N'Cancelado');
GO

INSERT INTO Prestamo.Garantias (GarantiasCodigo, GarantiasDescripcion)
VALUES
    ('GA01', N'Garantía hipotecaria sobre inmueble'),
    ('GA02', N'Garantía vehicular'),
    ('GA03', N'Aval personal');
GO

INSERT INTO Prestamo.PoliticaCredito
    (PoliticaCreditoCodigo, TiposPrestamoCodigo,
     PoliticaCreditoMontoMinimo, PoliticaCreditoMontoMaximo)
VALUES
    ('PC01', 'TP01',   500.00,  30000.00),
    ('PC02', 'TP02',  5000.00, 120000.00),
    ('PC03', 'TP03', 20000.00, 500000.00),
    ('PC04', 'TP04',  1000.00,  80000.00);
GO

DISABLE TRIGGER Prestamo.trg_Prestamos_ValidarHU02 ON Prestamo.Prestamos;
ALTER TABLE Prestamo.Prestamos NOCHECK CONSTRAINT PrestamosMontoCK, PrestamosPlazoCK, PrestamosTEACK;
GO

INSERT INTO Prestamo.Prestamos
    (PrestamosCodigo, ClientesCodigo, TiposPrestamoCodigo,
     PrestamosMontoSolicitado, PrestamosPlazoCuotas, PrestamosTEA,
     ModalidadesPagoCodigo, PrestamosFechaDesembolso, MonedasCodigo,
     GarantiasCodigo, PrestamosObservaciones, PrestamosDescripcionDestino,
     EstadosPrestamoCodigo)
VALUES
    -- HU-03 Generar Cronograma de Pagos (códigos según el documento)
    ('PR0001', 'CL01', 'TP01', 10000.00,   5,    0.2000, 'MP01', '2026-04-01', 'MO01', NULL,   N'HU-03 CP01 - Vigente (Juan Carlos Ramírez Torres)', N'Consumo personal', 'EP01'),
    ('PR0002', 'CL06', 'TP01', 10000.00,   5,    0.2000, 'MP01', '2026-04-01', 'MO01', NULL,   N'HU-03 CP02/CP03 - Vigente, Anexo 1 (S/ 10,000, 5 cuotas, 20%)', N'Capital personal', 'EP01'),
    ('PR0005', 'CL08', 'TP01', 15000.00,  12,    0.2400, 'MP01', '2026-04-01', 'MO01', NULL,   N'HU-03 CP09/CP10 - Vigente (S/ 15,000, 12 cuotas, 24%)', N'Equipamiento', 'EP01'),
    ('PR0009', 'CL06', 'TP01', 10000.00,   5,    0.2000, 'MP01', '2026-04-01', 'MO01', NULL,   N'HU-03 CP04 - Cancelado (no vigente)', NULL, 'EP05'),
    ('PR0010', 'CL06', 'TP01',     0.00,   5,    0.2000, 'MP01', '2026-04-01', 'MO01', NULL,   N'HU-03 CP05 - Monto S/ 0.00', NULL, 'EP01'),
    ('PR0011', 'CL01', 'TP01', 10000.00,   0,    0.0000, 'MP01', '2026-04-01', 'MO01', NULL,   N'HU-03 CP07 - Plazo 0 y TEA 0%', NULL, 'EP01'),
    ('PR0016', 'CL10', 'TP01', 10000.00, 12.25, 0.4501, 'MP01', '2026-04-01', 'MO01', NULL,   N'HU-03 CP06 - Plazo 12.25 y TEA 45.01%', NULL, 'EP01'),
    ('PR0017', 'CL04', 'TP01',     NULL,   5,    0.2000, 'MP01', '2026-04-01', 'MO01', NULL,   N'HU-03 CP08 - Monto vacío', NULL, 'EP01'),
    ('PR0018', 'CL09', 'TP01', 10000.00, NULL,   0.2000, 'MP01', '2026-04-01', 'MO01', NULL,   N'HU-03 CP08 - Plazo vacío', NULL, 'EP01'),
    ('PR0019', 'CL18', 'TP01', 10000.00,   5,      NULL, 'MP01', '2026-04-01', 'MO01', NULL,   N'HU-03 CP08 - TEA vacía', NULL, 'EP01'),
    ('PR0020', 'CL15', 'TP01', 10000.00,   5,    0.2000, 'MP01',         NULL, 'MO01', NULL,   N'HU-03 CP08 - Fecha de desembolso vacía', NULL, 'EP01'),

    -- HU-02 Registrar Préstamo
    ('PR0003', 'CL02', 'TP01',  5000.00,  12,    0.3000, 'MP01', '2025-10-01', 'MO01', NULL,   N'HU-02 CP03 - Moroso (María Fernanda Gómez López)', NULL, 'EP02'),
    ('PR0008', 'CL14', 'TP02', 40000.00,  36,    0.1800, 'MP01', '2026-10-15', 'MO01', 'GA02', N'HU-02 CP09 - Vigente (Edwin Raúl Mendoza Torres)', N'Compra de vehículo', 'EP01'),

    -- Estado Incumplimiento
    ('PR0004', 'CL05', 'TP04',  8000.00,   6,    0.2500, 'MP01', '2025-01-01', 'MO01', NULL,   N'Incumplimiento (Luis Alberto Vásquez Quispe)', NULL, 'EP03'),

    -- HU-01 Gestionar Cliente
    ('PR0006', 'CL16', 'TP01',  8000.00,  12,    0.2200, 'MP01', '2026-10-15', 'MO01', NULL,   N'HU-01 CP06-A - Vigente (DNI 74859623)', N'Consumo personal', 'EP01'),
    ('PR0007', 'CL17', 'TP01',  6000.00,  12,    0.2200, 'MP01', '2026-11-30', 'MO01', NULL,   N'HU-01 CP06-B - En evaluación (DNI 74859624)', N'Gastos personales', 'EP04');
GO

ALTER TABLE Prestamo.Prestamos WITH NOCHECK CHECK CONSTRAINT PrestamosMontoCK, PrestamosPlazoCK, PrestamosTEACK;
ENABLE TRIGGER Prestamo.trg_Prestamos_ValidarHU02 ON Prestamo.Prestamos;
GO

SELECT
    p.PrestamosCodigo,
    p.ClientesCodigo,
    c.ClientesNombres + ' ' + c.ClientesApellidos AS Cliente,
    e.EstadosPrestamoNombre AS Estado,
    p.PrestamosMontoSolicitado AS Monto,
    p.PrestamosPlazoCuotas AS Plazo,
    p.PrestamosTEA AS TEA,
    p.PrestamosFechaDesembolso AS FechaDesembolso,
    p.PrestamosObservaciones AS Escenario
FROM Prestamo.Prestamos AS p
INNER JOIN Cliente.Clientes AS c
    ON c.ClientesCodigo = p.ClientesCodigo
INNER JOIN Prestamo.EstadosPrestamo AS e
    ON e.EstadosPrestamoCodigo = p.EstadosPrestamoCodigo
ORDER BY p.PrestamosCodigo;
GO