package ca.vinaitsolution.vinafoodservice.prevision.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Présences réelles du tenant (VF-16). */
public interface PresenceReelleRepository {

    /** Présences lues au plus par site : 121 jours × 200 types de repas (ADR 0050). */
    int LIMITE_PAR_SITE = 25_000;

    /** La présence déjà saisie pour ce repas, s'il y en a une. */
    Optional<PresenceReelle> duRepas(LocataireId locataire, PresenceReelle.Repas repas);

    /** Ajoute une présence, ou remplace celle de même identifiant. */
    void enregistrer(PresenceReelle presence);

    /** Présences du site du premier au dernier jour inclus. */
    List<PresenceReelle> duSite(LocataireId locataire, SiteId site, LocalDate du, LocalDate au);

    /**
     * Présences de ces sites du premier au dernier jour inclus, lues en une fois (VF-81, ADR 0163) : les mêmes que {@link #duSite}
     * pour chacun, par jour au sein d'un site ; au plus {@value #LIMITE_PAR_SITE} × sites.
     */
    List<PresenceReelle> desSites(LocataireId locataire, Set<SiteId> sites, LocalDate du, LocalDate au);
}
