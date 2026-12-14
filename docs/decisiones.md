# Decisiones de diseño

- compileSdk 36 y targetSdk 35: la plataforma 35 no está instalada; compilar con 36 no cambia el comportamiento en ejecución, que fija targetSdk (CLAUDE.md pide 35).
- AGP 8.13.2 + Gradle 8.13 (no AGP 9): versión estable ya presente en el equipo; AGP 9 es un salto de versión mayor sin necesidad en el proyecto.
- Retrofit 2.11 y OkHttp 4.12 aunque existan Retrofit 3 y OkHttp 5: el stack fija Retrofit 2 y es lo que aparece en los apuntes.
- Artefactos Java de Navigation y Lifecycle (`navigation-fragment`, `lifecycle-viewmodel`), no los `-ktx`: el código es solo Java.
- Una única Activity con Navigation Component: los ids del menú inferior coinciden con los destinos de `nav_graph.xml` para que `NavigationUI` los enlace sin código.
- Las 4 pestañas son destinos de primer nivel en `AppBarConfiguration`: no muestran la flecha «atrás».
- `EdgeToEdge.enable()` en `MainActivity`: con targetSdk 35 Android 15 obliga a dibujar bajo las barras del sistema; así se ve igual en todas las versiones. La barra superior recibe el margen de la barra de estado y `BottomNavigationView` el de la barra de navegación.
- Tema `Theme.Material3.DayNight.NoActionBar` con colores propios (verde montaña) en `values/colors.xml` y `values-night/colors.xml`: un único `themes.xml` y el modo oscuro solo cambia la paleta. Se definen también los colores de superficie (`colorSurfaceContainer*`) para que la barra inferior no use el morado por defecto de Material 3.
- `network_security_config` sin tráfico en claro desde la fase 0 (regla 8).
- Iconos de las pestañas como vectores de Material Icons (licencia Apache 2.0); la etiqueta de cada pestaña sirve de descripción para TalkBack.
- Los permisos del manifiesto se añaden en la fase que los usa, no en la fase 0.
