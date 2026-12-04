package ca.vinaitsolution.vinafoodservice.prevision.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Présences réelles du tenant (VF-16). */
public interface PresenceReelleRepository {

    /** La présence déjà saisie pour ce repas, s'il y en a une. */
    Optional<PresenceReelle> duRepas(LocataireId locataire, PresenceReelle.Repas repas);

    /** Ajoute une présence, ou remplace celle de même identifiant. */
    void enregistrer(PresenceReelle presence);

    /** Présences du site du premier au dernier jour inclus. */
    List<PresenceReelle> duSite(LocataireId locataire, SiteId site, LocalDate du, LocalDate au);
}
