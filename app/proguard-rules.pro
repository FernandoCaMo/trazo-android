# Reglas de R8 para la versión release (fase 7). Retrofit, OkHttp y AndroidX traen sus propias reglas; aquí solo
# va lo que Trazo usa por reflexión. Comprobado con la release instalada (ver docs/progreso.md, fase 7).

# Fase 3: Gson rellena los DTO de red por reflexión; R8 no debe renombrar ni quitar sus campos.
-keep class io.github.fernandocamo.trazo.data.remote.dto.** { *; }
