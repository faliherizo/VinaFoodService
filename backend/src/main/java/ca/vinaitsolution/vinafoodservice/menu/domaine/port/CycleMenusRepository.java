package ca.vinaitsolution.vinafoodservice.menu.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.Optional;

/** Cycles de menus du tenant. */
public interface CycleMenusRepository {

    void ajouter(CycleMenus cycle);

    /** Vide pour un cycle inconnu ou d'un autre tenant. */
    Optional<CycleMenus> charger(LocataireId locataire, CycleId cycle);

    /** Enregistre l'état et les journées d'exception du cycle. */
    void mettreAJour(CycleMenus cycle);
}
