-- MariaDB 10.4+ para una base completamente vacía. Seleccionar el destino antes de ejecutar.
-- No aplicar en instalaciones anteriores. No se crean usuarios ni contraseñas.
DELIMITER //
BEGIN NOT ATOMIC
    IF DATABASE() IS NULL OR EXISTS (
        SELECT 1 FROM information_schema.tables WHERE table_schema = DATABASE()
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Selecciona una base nueva y vacía';
    END IF;

    CREATE TABLE granjas (
        id BIGINT PRIMARY KEY AUTO_INCREMENT,
        nombre VARCHAR(255),
        ubicacion VARCHAR(255)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

    CREATE TABLE usuarios (
        id BIGINT PRIMARY KEY AUTO_INCREMENT,
        id_granja BIGINT NULL,
        nombre VARCHAR(255),
        password VARCHAR(255),
        rol ENUM('OPERARIO','SUPERVISOR','JEFATURA','ADMINISTRADOR') NOT NULL,
        rut VARCHAR(255) NOT NULL,
        estado ENUM('ACTIVA','PENDIENTE','DESACTIVADA') NOT NULL DEFAULT 'ACTIVA',
        UNIQUE KEY uq_usuarios_rut (rut)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

    CREATE TABLE silos (
        id BIGINT PRIMARY KEY AUTO_INCREMENT,
        capacidad_total DOUBLE NOT NULL,
        codigo VARCHAR(255),
        estado_silo ENUM('ADVERTENCIA','CRITICO','NORMAL'),
        fecha_actualizacion DATETIME(6),
        id_granja BIGINT,
        nivel_actual DOUBLE NOT NULL,
        tipo_alimento VARCHAR(120)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

    CREATE TABLE movimientos (
        id BIGINT PRIMARY KEY AUTO_INCREMENT,
        cantidad DOUBLE,
        fecha DATETIME(6),
        id_silo BIGINT,
        id_usuario BIGINT,
        tipo_movimiento ENUM('CARGA','CONSUMO','DESCARGA'),
        nivel_anterior DOUBLE,
        nivel_posterior DOUBLE,
        observaciones VARCHAR(500),
        id_reposicion BIGINT
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

    CREATE TABLE alertas (
        id BIGINT PRIMARY KEY AUTO_INCREMENT,
        fecha DATETIME(6),
        id_silo BIGINT,
        leida BIT(1),
        mensaje VARCHAR(255),
        tipo ENUM('ADVERTENCIA','CRITICO','NORMAL')
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

    CREATE TABLE seguimientos_silo (
        id BIGINT PRIMARY KEY AUTO_INCREMENT,
        descripcion VARCHAR(500),
        estado ENUM('CANCELADA','COMPLETADA','PENDIENTE','PROGRAMADA','RESUELTA'),
        fecha DATETIME(6),
        fecha_actualizacion DATETIME(6),
        fecha_programada DATETIME(6),
        id_movimiento BIGINT,
        id_responsable BIGINT,
        id_silo BIGINT,
        id_usuario BIGINT,
        respuesta VARCHAR(500),
        tipo ENUM('INCIDENCIA','REPOSICION'),
        cantidad_programada DOUBLE,
        cantidad_recibida DOUBLE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

    -- Una granja inicial permite asignar la primera cuenta sin activar el cargador demo.
    INSERT INTO granjas (nombre, ubicacion) VALUES ('Granja Central', 'Melipilla');
END//
DELIMITER ;
SELECT id, nombre FROM granjas;
