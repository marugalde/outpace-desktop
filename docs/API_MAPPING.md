# Mapeo de API

| Operacion | Endpoint |
|---|---|
| Salud | `GET /healthz` |
| Resumen | `GET /engine` |
| Streams activos | `GET /streams` |
| Estado de stream | `GET /streams/{network}/{id}/status` |
| Busqueda | `GET /search?query={query}&page={page}&page_size={size}` |
| MPEG-TS | `GET /streams/ace/{cid:<id>\|ih:<hash>\|bare-id}` |
| HLS | `GET /streams/ace/{selector}.m3u8` |
| Compat AceStream | `GET /server/api?method=get_version` |
| Properties | `GET/PATCH /properties` |
| Cast targets | `GET /cast/targets` |
| Cast play | `POST /cast/targets/{target}/play` |
| Cast stop | `POST /cast/targets/{target}/stop` |
| Cast status | `GET /cast/targets/{target}/status` |

El endpoint por defecto es `http://127.0.0.1:6878`. Las URLs remotas se guardan como
`http://host:port` o `https://host`, aceptando prefijos HTTP y HTTPS solo con autorizacion
explicita del usuario.
