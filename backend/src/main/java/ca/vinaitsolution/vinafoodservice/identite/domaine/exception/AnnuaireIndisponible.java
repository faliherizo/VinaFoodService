package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RefusTemporaire;

import java.time.Duration;

/**
 * Annuaire de l'organisme injoignable, certificat non reconnu ou compte de service refusé (ADR 0045) : panne commune à toutes les
 * personnes (503), jamais comptée comme un échec de la personne.
 */
public class AnnuaireIndisponible extends RefusTemporaire {

    public static final String CODE = "identite.annuaire.indisponible";
    static final Duration REPRISE = Duration.ofSeconds(30);

    public AnnuaireIndisponible() {
        super(CODE, REPRISE);
    }
}
