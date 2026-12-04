package ca.vinaitsolution.vinafoodservice.prevision.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;

import java.util.List;
import java.util.Optional;

/** Contingents du tenant. */
public interface ContingentRepository {

    int LIMITE = 200;

    /** @throws ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.NomContingentDejaUtilise si le nom est pris */
    void ajouter(Contingent contingent);

    /** Vide pour un contingent inconnu ou d'un autre tenant. */
    Optional<Contingent> charger(LocataireId locataire, ContingentId contingent);

    /** Contingents du tenant, par nom ; jamais plus de {@value #LIMITE}, plafond appliqué à la création. */
    List<Contingent> lister(LocataireId locataire);

    /** Nombre de contingents du tenant. */
    long compterContingents(LocataireId locataire);
}
