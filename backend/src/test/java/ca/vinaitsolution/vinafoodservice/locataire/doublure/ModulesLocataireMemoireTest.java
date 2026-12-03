package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesLocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;

import java.util.UUID;

/** Contrat des modules désactivés contre la doublure. */
class ModulesLocataireMemoireTest implements ModulesLocataireContrat {

    private final ModulesLocataireMemoire memoire = new ModulesLocataireMemoire();

    @Override
    public ModulesLocataireRepository modules() {
        return memoire;
    }

    @Override
    public ModulesLocataireLecture lecture() {
        return memoire;
    }

    @Override
    public LocataireId tenantInscrit() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        memoire.inscrire(locataire);
        return locataire;
    }
}
