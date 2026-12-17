-- MariaDB. Solo sobre una COPIA verificada y con la aplicación detenida.
-- Seleccionar antes la base de destino. No se selecciona la original automáticamente.
-- Revisar SHOW CREATE TABLE usuarios y respaldar antes de autorizar el DDL.
-- El DDL hace commit implícito. No se eliminan ni se reasignan registros.
DELIMITER //
BEGIN NOT ATOMIC
    IF DATABASE() IS NULL OR (SELECT COUNT(*) FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'usuarios'
        AND column_name IN ('id','nombre','rut','rol','password','id_granja')) <> 6 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Verificar base y estructura de usuarios';
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
               AND table_name = 'usuarios' AND column_name = 'estado') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Estado ya existe. Revisar si la migración fue aplicada';
    END IF;
    IF EXISTS (SELECT 1 FROM usuarios WHERE rut IS NULL OR BINARY rut NOT REGEXP '^[0-9]{7,8}-[0-9K]$'
               OR rol IS NULL OR rol NOT IN ('OPERARIO','SUPERVISOR','JEFATURA','ADMINISTRADOR'))
       OR EXISTS (SELECT rut FROM usuarios GROUP BY rut HAVING COUNT(*) > 1) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Revisar RUT, duplicados y roles antes de migrar';
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
               AND table_name = 'usuarios' AND column_name = 'id_granja'
               AND (data_type <> 'bigint' OR column_type LIKE '%unsigned%')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Revisar tipo de id_granja sin cambiar su signo ni tamaño';
    END IF;

    ALTER TABLE usuarios
        MODIFY COLUMN rol ENUM('OPERARIO','SUPERVISOR','JEFATURA','ADMINISTRADOR') NOT NULL,
        MODIFY COLUMN id_granja BIGINT NULL,
        ADD COLUMN estado ENUM('ACTIVA','PENDIENTE','DESACTIVADA') NOT NULL DEFAULT 'ACTIVA',
        ADD UNIQUE INDEX uq_usuarios_rut (rut);
END//
DELIMITER ;
-- Comprobar el total y los estados sin mostrar datos personales.
SELECT estado, COUNT(*) AS total FROM usuarios GROUP BY estado;
