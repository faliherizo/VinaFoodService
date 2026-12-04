package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.recette.doublure.ReferencesRecetteContrat;

import java.util.UUID;

class ReferencesRecetteMemoireTest implements ReferencesRecetteContrat {

    private final RecetteDoublures.References memoire = new RecetteDoublures.References();

    @Override
    public ReferencesRecette references() {
        return memoire;
    }

    @Override
    public LocataireId locataire() {
        return RecetteFabrique.locataire();
    }

    @Override
    public UUID designer(ReferencesRecette.Usage usage, String code) {
        UUID id = UUID.randomUUID();
        memoire.ajouterValeur(usage, id, code);
        return id;
    }
}
