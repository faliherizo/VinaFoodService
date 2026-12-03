package ca.vinaitsolution.vinafoodservice.locataire.domaine.port;

import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;

import java.util.Optional;

/**
 * Catalogue des offres de la plateforme (ADR 0020) : données de l'éditeur, communes à tous les tenants ; désignées par un identifiant
 * de l'éditeur ({@link OffreId}) que la règle ArchUnit 9 admet à la place du tenant, dans le seul module {@code locataire}.
 */
public interface OffreRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeOffreDejaUtilise si le code est déjà au catalogue */
    void ajouter(Offre offre);

    void mettreAJour(Offre offre);

    Optional<Offre> charger(OffreId id);

    /** Vrai si au moins un tenant a cette offre. */
    boolean estAttribuee(OffreId id);
}
