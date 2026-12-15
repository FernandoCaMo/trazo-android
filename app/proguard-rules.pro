# Reglas de R8 para la versión release (se completan en la fase 7).

# Fase 3: Gson rellena los DTO de red por reflexión; R8 no debe renombrar ni quitar sus campos.
-keep class io.github.fernandocamo.trazo.data.remote.dto.** { *; }
