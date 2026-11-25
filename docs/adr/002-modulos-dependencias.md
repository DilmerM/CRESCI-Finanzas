# ADR-002: Reglas de dependencia entre módulos Android

**Fecha:** 2026-11-23  
**Estado:** Aceptado

## Reglas

| Módulo | Puede depender de | Nunca depende de |
|--------|------------------|------------------|
| `core:model`  | — (Kotlin puro) | Todo |
| `core:domain` | `core:model` | Android, Room, Ktor |
| `core:database` | `core:model` | `core:domain`, features |
| `core:network` | `core:model` | Room, features |
| `core:data`   | `domain`, `database`, `network`, `sync` | features |
| `core:sync`   | `database`, `network` | features, domain |
| `core:media`  | `database` | features, network |
| `core:designsystem` | Compose BOM | domain, data |
| `core:ui`     | `designsystem` | domain, data |
| `feature:*`   | `domain`, `model`, `designsystem`, `ui` | Room, Ktor, database |
| `app`         | Todos | — |

## Motivación

- `model` y `domain` sin Android → reutilizables en KMP (iOS) sin reescribir.
- `feature:*` sin Room/Ktor → fácil de testear, fácil de reubicar.
- Separar un feature en microservicio no requiere cambiar ninguna interfaz de dominio.
