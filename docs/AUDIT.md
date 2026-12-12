# Auditoria de Outpace Android y Engine

## Alcance

La referencia Android es `outpace-stream/outpace-android` y el motor es `outpace-stream/outpace-engine`.
Ambos repositorios se analizaron en su estado clonado antes de iniciar la implementacion.

## Aplicacion Android

- Navegacion principal: tres pantallas, `Home`, `Search` y `Settings`.
- Pantallas secundarias: reproducir, gestionar versiones, logs, licencias, remoto y cast.
- Tema claro principal con fondo `#F4F6F9`, superficie `#FFFFFF`, texto `#14171C`,
  texto secundario `#5B6472`, acento `#1F6FEB`, verde `#1A7F37`, ambar `#9A6700` y rojo `#CF222E`.
- Home contiene estado del motor, accion unica Start/Stop, entrada de contenido, streams activos
  y recientes.
- Search usa `GET /search`, paginacion y resultados agrupados por canal.
- Settings separa conexion de motores, motor local, configuracion de motor, ajustes de app,
  actualizaciones y licencia.
- El motor es un proceso hijo no enlazado a la interfaz. La app no incluye un reproductor.

## Outpace Engine

- Comando principal: `outpace serve`.
- Salud: `GET /healthz` debe responder `ok`.
- Estado: `GET /engine`, `GET /streams` y `/streams/{network}/{id}/status`.
- Busqueda opt-in: `GET /search?query=...&page=...&page_size=...`.
- Reproduccion nativa: `/streams/ace/cid:<id>` y `/streams/ace/ih:<infohash>`.
- MPEG-TS continuo: `.ts`; HLS: `.m3u8`.
- DLNA: `/cast/targets`, `/cast/targets/{id}/play`, `/stop` y `/status`, disponible desde engine 1.2.0.
- Releases oficiales: `outpace-stream/outpace-engine` publica archivos
  `outpace-<version>-<target>.tar.gz` con checksum lateral.

## Persistencia y privacidad

Android guarda preferencias, motores remotos, version local seleccionada, recientes y consultas
recientes. La direccion HTTP local debe permanecer en loopback salvo activacion explicita.
No se registran secretos ni tokens de proxy en logs.

## Dependencias Android sin equivalencia directa

- Foreground service: desktop usa proceso supervisor del proceso y tray opcional segun OS.
- Battery optimization: no aplica.
- Boot receiver: se evaluara como inicio de sistema segun plataforma.
- Android intent/share/chooser: desktop usa URL protocols, clipboard y reproductores externos detectados.
- DLNA discovery: se delegara en el motor cuando el target del Engine soporte cast.
