-- tablas de la plataforma; sirve igual en SQL Server y en la base local (H2)

CREATE TABLE Usuario (
    id INT IDENTITY(1,1) PRIMARY KEY,
    rol VARCHAR(20) NOT NULL CHECK (rol IN ('MODERADOR', 'VENDEDOR', 'COLECCIONISTA')),
    identificacion NVARCHAR(30) NOT NULL UNIQUE,
    nombre NVARCHAR(150) NOT NULL,
    correo NVARCHAR(150) NOT NULL,
    fechaNacimiento DATE NOT NULL,
    claveHash VARCHAR(100) NOT NULL,
    direccion NVARCHAR(200) NULL,
    moderaSubastas BIT DEFAULT 0 NOT NULL,
    activo BIT DEFAULT 1 NOT NULL
);

CREATE TABLE Categoria (
    id INT IDENTITY(1,1) PRIMARY KEY,
    nombre NVARCHAR(100) NOT NULL UNIQUE,
    descripcion NVARCHAR(255) NULL
);

CREATE TABLE Objeto (
    id INT IDENTITY(1,1) PRIMARY KEY,
    idDueno INT NOT NULL REFERENCES Usuario(id),
    idCategoria INT NOT NULL REFERENCES Categoria(id),
    nombre NVARCHAR(150) NOT NULL,
    descripcion NVARCHAR(255) NULL,
    estado VARCHAR(20) NOT NULL,
    fechaCompra DATE NOT NULL
);

CREATE TABLE Subasta (
    id INT IDENTITY(1,1) PRIMARY KEY,
    idCreador INT NOT NULL REFERENCES Usuario(id),
    idModerador INT NULL REFERENCES Usuario(id),
    precioMinimo DECIMAL(12,2) NOT NULL CHECK (precioMinimo > 0),
    vencimiento DATETIME2 NOT NULL,
    estado VARCHAR(20) DEFAULT 'ACTIVA' NOT NULL,
    fechaOrden DATETIME2 NULL,
    calificacionAlCreador INT DEFAULT 0 NOT NULL,
    calificacionAlGanador INT DEFAULT 0 NOT NULL
);

CREATE TABLE SubastaObjeto (
    idSubasta INT NOT NULL REFERENCES Subasta(id),
    idObjeto INT NOT NULL REFERENCES Objeto(id),
    PRIMARY KEY (idSubasta, idObjeto)
);

CREATE TABLE Oferta (
    id INT IDENTITY(1,1) PRIMARY KEY,
    idSubasta INT NOT NULL REFERENCES Subasta(id),
    idOferente INT NOT NULL REFERENCES Usuario(id),
    monto DECIMAL(12,2) NOT NULL,
    fecha DATETIME2 NOT NULL
);
