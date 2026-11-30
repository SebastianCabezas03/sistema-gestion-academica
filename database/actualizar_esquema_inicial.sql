-- Migración para la versión inicial de cinco tablas, sobre una copia de la base.
-- Requiere docente y curso en singular, y usuarios sin alumno_id ni docente_id.
-- Revisar los datos y las condiciones de INTEGRACION.md antes de ejecutar.
RENAME TABLE docente TO docentes, curso TO cursos;

ALTER TABLE alumnos MODIFY correo VARCHAR(150) NOT NULL;
ALTER TABLE docentes
    MODIFY nombres VARCHAR(100) NOT NULL,
    MODIFY apellidos VARCHAR(100) NOT NULL,
    MODIFY correo VARCHAR(150) NOT NULL,
    MODIFY especialidad VARCHAR(100) NOT NULL,
    MODIFY telefono VARCHAR(20),
    ADD CONSTRAINT uk_docentes_correo UNIQUE (correo);
ALTER TABLE cursos DROP FOREIGN KEY fk_curso_docente;
ALTER TABLE cursos
    MODIFY nombre_curso VARCHAR(100) NOT NULL,
    MODIFY docente_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_curso_docente FOREIGN KEY (docente_id) REFERENCES docentes(id);
ALTER TABLE usuarios
    ADD COLUMN alumno_id BIGINT UNIQUE,
    ADD COLUMN docente_id BIGINT UNIQUE,
    ADD CONSTRAINT fk_usuario_alumno FOREIGN KEY (alumno_id) REFERENCES alumnos(id),
    ADD CONSTRAINT fk_usuario_docente FOREIGN KEY (docente_id) REFERENCES docentes(id);
-- A continuación importar gestion_academica.sql para agregar las tablas nuevas.
