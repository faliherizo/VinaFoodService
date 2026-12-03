package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DelaiInactivite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DureeAbsolueSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeSession;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de session d'un tenant (B.8.3, ST-25 ; VM-02b) : délai d'inactivité et, au besoin, durée absolue plus stricte que celle de
 * la plateforme. Un seul jeu par tenant, remplacé d'un bloc.
 */
public record ParametresSession(LocataireId locataire, DelaiInactivite inactivite, Optional<DureeAbsolueSession> dureeAbsolue) {

    public ParametresSession {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(inactivite, "inactivite");
        Objects.requireNonNull(dureeAbsolue, "dureeAbsolue");
    }

    /** Sans durée absolue propre au tenant : seule celle de la plateforme s'applique. */
    public ParametresSession(LocataireId locataire, DelaiInactivite inactivite) {
        this(locataire, inactivite, Optional.empty());
    }

    /** Paramètres d'un tenant qui n'en a pas encore défini. */
    public static ParametresSession parDefaut(LocataireId locataire) {
        return new ParametresSession(locataire, DelaiInactivite.DEFAUT);
    }

    /** Période d'une session locale authentifiée à cet instant. */
    public PeriodeSession periode(Instant authentifieLe) {
        return new PeriodeSession(inactivite.duree(), authentifieLe, dureeAbsolue);
    }
}
