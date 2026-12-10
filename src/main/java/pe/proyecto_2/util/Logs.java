package pe.proyecto_2.util;

import org.apache.commons.lang3.StringUtils;

/** Evita la inyección de líneas falsas en los logs (CWE-117) con datos que escribe el usuario. */
public final class Logs {

    private Logs() { }

    public static String limpio(String valor) {
        if (valor == null) {
            return "";
        }
        return StringUtils.abbreviate(valor.replaceAll("[\\p{Cntrl}]", "_"), 100);
    }
}
