-- Opcional si app.demo.enabled=false. No borra históricos ni cambia fechas de nivel.
-- Hibernate (ddl-auto=update) agrega las columnas y la tabla de seguimiento al iniciar.
-- Respaldar antes de aplicar cambios de esquema. Ejecutar sobre la base del proyecto.
UPDATE silos
SET estado_silo = CASE
    WHEN nivel_actual / capacidad_total * 100 < 20 THEN 'CRITICO'
    WHEN nivel_actual / capacidad_total * 100 <= 30 THEN 'ADVERTENCIA'
    ELSE 'NORMAL'
END
WHERE capacidad_total > 0;
