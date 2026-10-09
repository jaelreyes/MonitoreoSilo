-- Añade los niveles históricos sin borrar movimientos.
-- Ejecutar solo si ambas columnas todavía no existen.
USE monitoreo_silo_db;

ALTER TABLE movimientos
    ADD COLUMN nivel_anterior DOUBLE NULL,
    ADD COLUMN nivel_posterior DOUBLE NULL;