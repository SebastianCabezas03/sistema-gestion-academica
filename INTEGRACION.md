# Ejecutar el sistema académico

## Instalación en Windows

Se necesitan JDK 21, Node.js con npm compatible con Angular 20, MySQL o MariaDB de XAMPP y dos terminales. La aplicación usa las tablas alumnos, docentes, cursos, usuarios, matriculas, asistencias, evaluaciones y calificaciones.

1. Inicia MySQL en XAMPP. Crea la base `gestion_academica` con codificación utf8mb4. En phpMyAdmin selecciona esa base e importa `database/gestion_academica.sql`.
2. Usa una cuenta de base de datos con acceso a ese esquema. Para ejecutar la aplicación con el esquema ya instalado necesita SELECT, INSERT, UPDATE y DELETE.
3. Abre PowerShell 7 en la carpeta `backend` y configura la conexión. Sustituye el usuario si tu instalación usa otro. Conserva la clave JWT fuera del repositorio y reutilízala en los siguientes arranques.

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/gestion_academica'
$env:DB_USERNAME = 'app_gestion'
$env:DB_PASSWORD = Read-Host 'Contraseña de la cuenta de base de datos' -MaskInput
$env:APP_JWT_SECRET = Read-Host 'Clave JWT en Base64' -MaskInput
$env:ADMIN_PASSWORD = Read-Host 'Contraseña para crear el primer admin' -MaskInput
$env:DB_DDL_AUTO = 'validate'
./mvnw.cmd spring-boot:run
```

Para generar la clave JWT la primera vez, usa `[Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))` en PowerShell 7. El administrador inicial se llama `admin`. Su contraseña requiere al menos ocho caracteres y hasta 72 bytes. ADMIN_PASSWORD se utiliza al crear la cuenta.

4. En la otra terminal, desde `frontend`, ejecuta `npm ci` y después `npm start`. Abre [el inicio de sesión](http://localhost:4200/login). Mantén las dos terminales abiertas. En desarrollo, Angular reenvía las rutas `/api` usando `proxy.conf.json`. En producción, configura el servidor web para reenviar `/api` a Spring y servir `index.html` para la navegación de Angular.

## Actualizar una base existente

Haz una exportación completa y trabaja primero en una copia. Comprueba los nombres de las tablas con `SHOW TABLES` y sus columnas y claves con `SHOW CREATE TABLE`.

- **Esquema inicial de cinco tablas.** Si tienes `docente` y `curso` en singular y `usuarios` carece de ambos vínculos, revisa que cada curso tenga docente y nombre, cada alumno tenga correo y cada docente tenga nombres, apellidos, correo único y especialidad. Ajusta con el equipo los campos vacíos o que excedan las longitudes del SQL. Ejecuta `database/actualizar_esquema_inicial.sql` y después importa `database/gestion_academica.sql`. Vincula cada cuenta preexistente de alumno o docente a su ficha correcta usando su identificador verificado. MySQL confirma los cambios DDL por separado. Si un paso falla, restaura la copia antes de repetir la migración.
- **Esquema actual con tablas en plural.** Compara las definiciones con el SQL completo. Importarlo agrega tablas ausentes. Para tablas que ya existen, revisa columnas, índices y claves antes de aplicar cambios. Arranca la copia con `DB_DDL_AUTO=validate` y verifica los datos mediante las cuentas de los tres roles.
- **Esquema intermedio o datos del PR de nota final.** Conserva la columna de nota y los datos anteriores. Una nota final por matrícula no identifica una evaluación concreta. Antes de trasladarla a calificaciones, acuerda la evaluación de destino por curso y comprueba los totales con la copia. Si existen tablas tanto en singular como en plural, reconcilia las filas y referencias antes de renombrarlas.

## Demostración y pruebas

1. Como administrador, registra el docente y el alumno, crea el curso con su docente, matricula al alumno y crea ambas cuentas vinculadas.
2. Como docente, entra en Cursos, registra asistencia y abre Calificaciones. Elige el curso, crea una evaluación con fecha y guarda la nota. Para corregirla, elige de nuevo la evaluación y guarda el nuevo valor.
3. Como alumno, consulta Mis notas, Mi asistencia y Mi historial académico.
4. En Reportes académicos consulta matrícula y asistencia por curso. Puedes filtrar la asistencia por fechas. El administrador también ve estadísticas generales y rendimiento por curso.
5. Reinicia el backend y vuelve a entrar para comprobar que las notas persisten.

Para probar el backend, configura las variables anteriores apuntando a una base de prueba e invoca `./mvnw.cmd test`. En el frontend ejecuta `npm run test:ci` con Chrome instalado y `npm run build` para generar la entrega de producción.
