# Matriz de paridad funcional

| Funcionalidad | Android | Adaptacion desktop | Estado |
|---|---|---|---|
| Navegacion Home/Search/Settings | Tres tabs con rail inferior/lateral segun dispositivo | Ventana con sidebar adaptable | Implementado |
| Tema adaptable | Tema dinamico del sistema, claro y oscuro | Deteccion Linux/Windows en vivo; preferencia persistente | Implementado |
| Iconografia y menus | Iconos y acciones de Android | Iconos Material, menus Compose con contraste por tema y atajos | Implementado |
| Marca e iconos de app | Marca y launcher icons de Android | Logo oficial, iconos nativos por SO y acceso Windows Start Menu | Implementado |
| Dashboard y estado del motor | Estado coloreado y accion Start/Stop | Estado real via `/healthz` y `/streams` | Probado |
| Streams activos | `GET /streams` y estado por stream | API real y poll cada 2 s | Probado |
| Busqueda | `GET /search` con grupos y paginacion | API real y queries recientes | Implementado |
| Historial reciente | Ultimos 12 | Persistencia local, deduplicacion y re-play | Implementado |
| Motor local | Descarga, install, seleccion, arranque y parada | Versiones instaladas, seleccion, configuracion, parada real y adopcion de procesos existentes | Implementado |
| Motor remoto | Hasta 16, estado 15 s | Endpoints persistidos, seleccion y health-check | Implementado |
| Configuracion de motor | Variables `OUTPACE_*` | Puerto, LAN opt-in, seeding, inbound, port mapping, DLNA cast opt-in, compatibilidad y search | Implementado |
| Reproduccion externa | VLC y chooser Android | Seleccion persistente entre VLC/mpv y reproduccion MPEG-TS/HLS | Implementado |
| HLS y MPEG-TS | URLs `.m3u8` y nativas | URLs reales MPEG-TS/HLS | Implementado |
| DLNA/cast | `/cast/targets` | Preferencia opt-in, discovery, Cast y Stop; LAN opt-in advertido | Implementado |
| Logs | Bounded ring de stderr | Captura de proceso y redireccion a engine.log | Implementado |
| Versiones del motor | GitHub releases sin API obligatoria | Releases estables, instalacion y eliminacion versionada, SHA-256 y staging | Implementado |
| Actualizacion de app | APK sideload | Acceso al release desktop mas reciente; MSI Windows per-user con cierre de app/motor al actualizar | Implementado |
| Inicio/parada en arranque | Servicio/boot segun Android | Inicio de sesion en Linux/macOS/Windows | Implementado |
| Licencias y referencias | Actividad propia | Dialogo AGPL-3.0 con enlaces a repositorios de Android y Engine | Implementado |
