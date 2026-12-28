package io.github.fernandocamo.trazo.multimedia;

/**
 * Formato en que se guardan las fotos (RM-03, criterio c). WebP con pérdida desde Android 11
 * ({@code Bitmap.CompressFormat.WEBP_LOSSY} es de la API 30); antes, JPEG, que cualquier móvil
 * codifica y decodifica (docs/diseno-ud5.md, apartado 2.2). Sin clases de Android: se prueba en la JVM.
 */
public enum FormatoFoto {
    WEBP("image/webp", ".webp"),
    JPEG("image/jpeg", ".jpg");

    /** Android 11 (API 30, {@code Build.VERSION_CODES.R}). */
    static final int SDK_WEBP_CON_PERDIDA = 30;
    /** Calidad de compresión de las fotos guardadas (RM-03). */
    public static final int CALIDAD = 80;

    private final String mime;
    private final String extension;

    FormatoFoto(String mime, String extension) {
        this.mime = mime;
        this.extension = extension;
    }

    public String getMime() { return mime; }
    public String getExtension() { return extension; }

    /** El formato de salida para una versión de Android. */
    public static FormatoFoto para(int sdk) {
        return sdk >= SDK_WEBP_CON_PERDIDA ? WEBP : JPEG;
    }
}
