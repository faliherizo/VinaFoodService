package ca.vinaitsolution.vinafoodservice.prevision.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Facteurs de prévision du tenant (VF-16). */
public interface FacteurRepository {

    /** Plafond de facteurs par tenant : borne la lecture et le stockage. */
    long LIMITE = 1_000;

    void ajouter(FacteurPrevision facteur);

    Optional<FacteurPrevision> charger(LocataireId locataire, FacteurId id);

    void retirer(LocataireId locataire, FacteurId id);

    /** Facteurs du site qui chevauchent la période, du premier au dernier jour inclus, triés par début. */
    List<FacteurPrevision> duSite(LocataireId locataire, SiteId site, LocalDate du, LocalDate au);

    long compter(LocataireId locataire);
}
