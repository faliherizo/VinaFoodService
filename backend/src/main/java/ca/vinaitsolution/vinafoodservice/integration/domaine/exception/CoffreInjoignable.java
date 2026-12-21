package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

/**
 * Le coffre n'a pas répondu, a refusé l'accès ou a rendu une erreur (ADR 0188). Échec d'échange au code stable
 * {@value EchangeEchoue#COFFRE_INJOIGNABLE} : le disjoncteur du connecteur s'ouvre après les échecs consécutifs, comme pour un
 * fournisseur injoignable ; le message du coffre n'est jamais repris.
 */
public class CoffreInjoignable extends EchangeEchoue {

    public CoffreInjoignable() {
        super(COFFRE_INJOIGNABLE);
    }
}
