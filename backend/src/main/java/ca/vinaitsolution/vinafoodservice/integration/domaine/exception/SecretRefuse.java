package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

/**
 * Le fournisseur ou son serveur d'autorisation a refusé le secret présenté (HTTP 401 ou 403, ADR 0188) : le secret a peut-être tourné
 * au coffre. Le secret est relu une seule fois et l'appel rejoué ; un second refus est un échec d'échange au code donné.
 */
public class SecretRefuse extends EchangeEchoue {

    public SecretRefuse(String code) {
        super(code);
    }
}
