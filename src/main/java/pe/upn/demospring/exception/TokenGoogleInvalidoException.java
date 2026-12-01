package pe.upn.demospring.exception;

/** El ID token de Google es falso, vencido o fue emitido para otra aplicacion → 401. */
public class TokenGoogleInvalidoException extends RuntimeException {

    public TokenGoogleInvalidoException(String mensaje) {
        super(mensaje);
    }
}