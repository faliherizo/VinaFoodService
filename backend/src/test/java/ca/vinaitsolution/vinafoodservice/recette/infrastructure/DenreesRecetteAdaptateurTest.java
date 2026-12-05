package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.BaseNutritive;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.DenreesRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.recette.doublure.DenreesRecetteContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Contrat de la couche anticorruption des denrées contre le catalogue réel (PostgreSQL, RLS forcée). */
class DenreesRecetteAdaptateurTest extends IntegrationPostgres implements DenreesRecetteContrat {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UniteId gramme = CatalogueFabrique.unite();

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
    public UUID gramme() {
        return gramme.valeur();
    }

    @Override
    public UUID connaitreNourrie(boolean parPortion) {
        Denree denree = CatalogueFabrique.denree(locataire, "PRO-0001");
        catalogue.ajouter(denree);
        Denree fichee = denree.modifier(CatalogueFabrique.fiche("PRO-0001", "Poulet", new CategorieId(UUID.randomUUID()), Map.of()),
                CatalogueFabrique.surVersion(denree));
        Denree convertie = fichee.definirConversions(Map.of(gramme, new FacteurConversion(new BigDecimal("0.001"))),
                CatalogueFabrique.surVersion(fichee));
        Map<Nutriment, BigDecimal> energie = Map.of(Nutriment.ENERGIE, new BigDecimal("120"));
        ValeursNutritives valeurs = parPortion
                ? new ValeursNutritives(BaseNutritive.PORTION, Optional.of(new Quantite(new BigDecimal("250"), gramme)), energie, Optional.empty())
                : new ValeursNutritives(BaseNutritive.CENT_GRAMMES, Optional.empty(), energie, Optional.empty());
        catalogue.mettreAJour(convertie.definirValeursNutritives(valeurs, CatalogueFabrique.surVersion(convertie)), denree.revision().version());
        return denree.id().valeur();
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
