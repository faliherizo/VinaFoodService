package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.recette.doublure.DenreesRecetteContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Contrat de la couche anticorruption des denrées contre le catalogue réel (PostgreSQL, RLS forcée). */
class DenreesRecetteAdaptateurTest extends IntegrationPostgres implements DenreesRecetteContrat {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private DenreesRecette denrees;

    @Autowired
    private DenreeRepository catalogue;

    @Override
    public DenreesRecette denrees() {
        return denrees;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public UUID connaitre(String code, String nom, boolean estActive, Map<UUID, PresenceAllergene> allergenes) {
        Denree denree = CatalogueFabrique.denree(locataire, code);
        catalogue.ajouter(denree);
        Denree fichee = denree.modifier(CatalogueFabrique.fiche(code, nom, new CategorieId(UUID.randomUUID()), allergenes.entrySet().stream()
                .collect(Collectors.toMap(entree -> new AllergeneId(entree.getKey()),
                        entree -> ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene.valueOf(entree.getValue().name())))),
                CatalogueFabrique.surVersion(denree));
        catalogue.mettreAJour(estActive ? fichee : fichee.retirer(CatalogueFabrique.surVersion(fichee)), denree.revision().version());
        return denree.id().valeur();
    }
}
