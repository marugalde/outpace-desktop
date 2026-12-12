# Arquitectura

La aplicacion usa Compose Multiplatform Desktop sobre JVM 21 y separa:

- `ui`: aplicacion, tema, navegacion y pantallas.
- `api`: cliente HTTP y modelos JSON.
- `engine`: supervisor de procesos, instalacion y configuracion.
- `storage`: preferencias e historial persistente.
- `playback`: deteccion y ejecucion de reproductores.
- `cast`: integracion DLNA delegada al Engine.

El proceso se inicia con `outpace serve`; el estado operativo solo se considera Running despues
de recibir `ok` en `/healthz`. Los cambios de configuracion usan las variables `OUTPACE_*` del
arranque local y no se reimplementa el motor.
