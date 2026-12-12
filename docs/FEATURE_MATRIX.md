# Matriz de paridad funcional

| Funcionalidad | Android | Adaptacion desktop | Estado |
|---|---|---|---|
| Navegacion Home/Search/Settings | Tres tabs con rail inferior/lateral segun dispositivo | Ventana con sidebar adaptable | Implementado |
| Dashboard y estado del motor | Estado coloreado y accion Start/Stop | Estado real via `/healthz` y `/streams` | Probado |
| Streams activos | `GET /streams` y estado por stream | API real y poll cada 2 s | Probado |
| Busqueda | `GET /search` con grupos y paginacion | API real y queries recientes | Implementado |
| Historial reciente | Ultimos 12 | Persistencia local base | En desarrollo |
| Motor local | Descarga, install, seleccion, arranque y parada | Release oficial verificado y proceso JVM | Probado en Linux ARM64 |
| Motor remoto | Hasta 16, estado 15 s | Base de URL configurable | En desarrollo |
| Configuracion de motor | Variables `OUTPACE_*` | Arranque local con variables base | En desarrollo |
| Reproduccion externa | VLC y chooser Android | Deteccion VLC/mpv y apertura URL | Implementado |
| HLS y MPEG-TS | URLs `.m3u8` y nativas | URLs reales MPEG-TS/HLS | Implementado |
| DLNA/cast | `/cast/targets` | Discovery, Cast y Stop via API del Engine 1.2.0+ | Implementado |
| Logs | Bounded ring de stderr | Captura de proceso y redireccion a engine.log | Implementado |
| Actualizacion del motor | GitHub releases sin API obligatoria | GitHub latest, SHA-256 y staging | Probado en Linux ARM64 |
| Actualizacion de app | APK sideload | Instaladores nativos | Pendiente |
| Inicio/parada en arranque | Servicio/boot segun Android | Adaptador por OS | Pendiente |
| Licencias | Actividad propia | Dialogo/pagina local | Pendiente |
