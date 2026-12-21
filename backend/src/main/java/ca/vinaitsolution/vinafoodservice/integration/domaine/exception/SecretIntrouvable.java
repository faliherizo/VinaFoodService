package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

/**
 * Le coffre ne connaît aucun secret sous ce nom pour ce tenant, ou il est vide (ADR 0188). Échec d'échange au code stable
 * {@value EchangeEchoue#SECRET_ABSENT} : il compte pour le disjoncteur du connecteur comme tout autre échec.
 */
public class SecretIntrouvable extends EchangeEchoue {

    public SecretIntrouvable() {
        super(SECRET_ABSENT);
    }
}
