package org.zabalburu.lauki.exception;

public class RetoActivoExistenteEnCursoException extends BusinessException {

    public RetoActivoExistenteEnCursoException(String nombreCurso, String nombreRetoActivo) {
        super("No se puede iniciar el reto porque el curso \"%s\" ya tiene un reto en curso: \"%s\". Finalízalo antes de iniciar otro."
                .formatted(nombreCurso, nombreRetoActivo));
    }
}
