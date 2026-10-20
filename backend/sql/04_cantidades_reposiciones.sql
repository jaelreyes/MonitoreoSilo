-- Seleccionar la base del proyecto antes de ejecutar.
-- Solo si las columnas no fueron creadas al iniciar el backend.
-- Se puede volver a ejecutar: conserva los datos y las columnas existentes.
SET @consulta = IF(
    EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
        AND table_name = 'seguimientos_silo' AND column_name = 'cantidad_programada'),
    'SELECT ''cantidad_programada ya existe'' AS resultado',
    'ALTER TABLE seguimientos_silo ADD COLUMN cantidad_programada DOUBLE NULL'
);
PREPARE migracion FROM @consulta;
EXECUTE migracion;
DEALLOCATE PREPARE migracion;

SET @consulta = IF(
    EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
        AND table_name = 'seguimientos_silo' AND column_name = 'cantidad_recibida'),
    'SELECT ''cantidad_recibida ya existe'' AS resultado',
    'ALTER TABLE seguimientos_silo ADD COLUMN cantidad_recibida DOUBLE NULL'
);
PREPARE migracion FROM @consulta;
EXECUTE migracion;
DEALLOCATE PREPARE migracion;
