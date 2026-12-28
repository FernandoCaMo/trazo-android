package io.github.fernandocamo.trazo.domain;

import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Tipo de un contenido de la tabla {@code multimedia} (RM-14): qué tipos MIME se aceptan de cada
 * uno y cuál se genera. Sin dependencias de Android para probarlo en la JVM.
 */
public enum TipoMedio {
    FOTO("image/"),
    AUDIO("audio/"),
    VIDEO("video/");

    /** Notas de voz: AAC dentro de MPEG-4 ({@code .m4a}). */
    public static final String MIME_NOTA = "audio/mp4";
    /** Vídeos convertidos: H.264 y AAC dentro de MPEG-4. */
    public static final String MIME_VIDEO = "video/mp4";

    private final String prefijo;

    TipoMedio(String prefijo) {
        this.prefijo = prefijo;
    }

    /** ¿El tipo MIME de un archivo que entra encaja con este tipo? {@code image/*} para fotos, etc. */
    public boolean acepta(@Nullable String mime) {
        return mime != null && mime.toLowerCase(Locale.ROOT).startsWith(prefijo);
    }

    /** Tipo de un MIME, o {@code null} si no es imagen, audio ni vídeo. */
    @Nullable
    public static TipoMedio de(@Nullable String mime) {
        for (TipoMedio t : values()) if (t.acepta(mime)) return t;
        return null;
    }
}
