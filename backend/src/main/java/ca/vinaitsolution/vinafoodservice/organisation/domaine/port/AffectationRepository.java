package ca.vinaitsolution.vinafoodservice.organisation.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;

import java.util.List;
import java.util.Optional;

/** Affectations des prestataires aux sites du tenant. */
public interface AffectationRepository {

    void ajouter(AffectationSite affectation);

    /**
     * Enregistre la fin d'une affectation existante, encore ouverte : la fin ne se fixe qu'une fois, même quand deux fins
     * arrivent en même temps.
     *
     * @throws ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationRefusee {@code TERMINEE} si une fin
     *                                                                                             est déjà enregistrée
     */
    void terminer(AffectationSite affectation);

    /** Vide pour une affectation inconnue, d'un autre partenaire ou d'un autre tenant. */
    Optional<AffectationSite> charger(LocataireId locataire, PartenaireId partenaire, AffectationId affectation);

    /** Affectations, terminées comprises, de tous les prestataires à un site (fermeture, VF-01d). */
    List<AffectationSite> duSite(LocataireId locataire, InstallationId installation);

    /** Affectations, terminées comprises, d'un partenaire à un site. */
    List<AffectationSite> duPartenaireAuSite(LocataireId locataire, PartenaireId partenaire, InstallationId installation);
}
