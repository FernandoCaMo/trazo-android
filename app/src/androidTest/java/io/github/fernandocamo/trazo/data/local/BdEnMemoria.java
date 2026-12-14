package io.github.fernandocamo.trazo.data.local;

import androidx.test.core.app.ApplicationProvider;

/** Cada test usa una BD nueva en memoria: no toca trazo.db ni depende del orden de los tests. */
final class BdEnMemoria {

    private BdEnMemoria() { }

    static TrazoDBHelper crear() {
        return new TrazoDBHelper(ApplicationProvider.getApplicationContext(), null);
    }
}
