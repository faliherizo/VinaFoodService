package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AppartenanceId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Un utilisateur travaille pour une organisation pendant une période (ADR 0101, 0201) : le donneur d'ordre, désigné positivement, ou
 * une organisation partenaire dont il ne voit que les sites desservis. Sans appartenance en vigueur, il n'a aucun accès.
 */
public record AppartenanceOrganisation(AppartenanceId id, LocataireId locataire, UtilisateurId utilisateur, CibleAppartenance cible,
                                       PeriodeAppartenance periode) {

    public AppartenanceOrganisation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(utilisateur, "utilisateur");
        Objects.requireNonNull(cible, "cible");
        Objects.requireNonNull(periode, "periode");
    }

    /** Même période, pour une autre cible : correction d'une période qui n'a pas couru au-delà de son premier jour. */
    public AppartenanceOrganisation corrigee(CibleAppartenance nouvelle) {
        return new AppartenanceOrganisation(id, locataire, utilisateur, nouvelle, periode);
    }

    /** Même appartenance, terminée ce jour (qui n'en fait plus partie). */
    public AppartenanceOrganisation termineeLe(LocalDate jour) {
        return new AppartenanceOrganisation(id, locataire, utilisateur, cible, periode.termineeLe(jour));
    }
}
