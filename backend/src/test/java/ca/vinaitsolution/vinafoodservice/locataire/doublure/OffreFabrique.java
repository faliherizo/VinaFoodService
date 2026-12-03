package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CompositionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.DefinitionOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.NomOffre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.QuotaLicences;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Offres d'essai : surveillance incluse, alertes en option, 10 licences incluses. */
public final class OffreFabrique {

    public static final CompositionOffre COMPOSITION = new CompositionOffre(Set.of(new CodeModule("surveillance")),
            Set.of(new CodeModule("alerte")));

    private OffreFabrique() {
    }

    public static Offre offre(String code, Optional<Integer> plafond) {
        return new Offre(new OffreId(UUID.randomUUID()), new CodeOffre(code), definition("Offre essentielle", plafond));
    }

    public static DefinitionOffre definition(String nom, Optional<Integer> plafond) {
        return new DefinitionOffre(new NomOffre(nom), COMPOSITION, new QuotaLicences(10, plafond));
    }
}
