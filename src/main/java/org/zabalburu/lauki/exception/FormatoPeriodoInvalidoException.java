package org.zabalburu.lauki.exception;

import java.time.Year;

public class FormatoPeriodoInvalidoException extends BusinessException {

    public FormatoPeriodoInvalidoException(String periodo) {
        super("El periodo académico '%s' no tiene un formato válido. Debe ser YYYY/YYYY (ej. %d/%d)"
                .formatted(periodo, Year.now().getValue(), Year.now().getValue() + 1));
    }
}
