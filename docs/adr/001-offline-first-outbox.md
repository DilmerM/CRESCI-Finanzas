# ADR-001: Offline-First con patrón Outbox

**Fecha:** 2026-11-23  
**Estado:** Aceptado  
**Decisores:** equipo CRESCI

## Contexto

La versión gratuita debe funcionar completamente sin internet. Los pequeños negocios
objetivo tienen conectividad irregular.

## Decisión

1. **Local-first**: toda escritura va primero a Room y retorna éxito inmediato.
2. **Outbox transaccional**: cada escritura de negocio inserta una fila en `outbox`
   dentro de la **misma** transacción de Room. Esto garantiza que nunca habrá datos
   locales sin su correspondiente evento pendiente de envío.
3. **WorkManager** (`OutboxSyncWorker`) procesa la tabla `outbox` cuando hay red.
4. **Idempotencia**: el backend acepta el mismo `id` varias veces sin duplicar.
5. **Pull incremental**: el cliente guarda un `cursor` (número de secuencia) en
   `sync_state`. El pull pide solo eventos posteriores al cursor.

## Consecuencias positivas
- La app es 100 % autónoma sin servidor.
- El sync puede ser añadido sin cambiar la lógica de dominio.
- Fácil de probar: los tests de domain/data no necesitan red.

## Consecuencias negativas
- Conflictos de merge en sync (se resolverán con "last-writer-wins" por timestamp).
- La tabla `outbox` crece si no hay red por mucho tiempo (límite de 50 filas/batch).
