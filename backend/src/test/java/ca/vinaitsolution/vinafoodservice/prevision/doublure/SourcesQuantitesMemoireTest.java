package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsConnus;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SurplusUtilisables;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Le contrat des sources des quantités, exécuté contre les doublures en mémoire (VF-18). */
class SourcesQuantitesMemoireTest implements SourcesQuantitesContrat {

    private final ParametresQuantitesMemoire parametres = new ParametresQuantitesMemoire();
    private final MetsOffertsMemoire menus = new MetsOffertsMemoire();
    private final MetsConnusMemoire mets = new MetsConnusMemoire();
    private final SurplusUtilisablesMemoire surplus = new SurplusUtilisablesMemoire();
    private final JeuQuantites jeu = new JeuQuantites(new LocataireId(UUID.randomUUID()), new SiteId(UUID.randomUUID()),
            LocalDate.of(2026, 11, 20), new TypeRepasId(UUID.randomUUID()), new MetsJeu(new RecetteId(UUID.randomUUID()),
            new RecetteId(UUID.randomUUID()), new TypePlatId(UUID.randomUUID()), new RecetteId(UUID.randomUUID()),
            new TypePlatId(UUID.randomUUID()), new RecetteId(UUID.randomUUID())));

    SourcesQuantitesMemoireTest() {
        menus.servir(jeu.locataire(), new MetsOfferts.Repas(jeu.site().valeur(), jeu.jour(), jeu.diner().valeur()),
                List.of(jeu.mets().saute().valeur(), jeu.mets().pouletCreme().valeur()));
        mets.connaitre(jeu.locataire(), jeu.mets().saute(), "Sauté", jeu.mets().casserole())
                .connaitre(jeu.locataire(), jeu.mets().pouletCreme(), "Poulet à la crème", jeu.mets().casserole())
                .connaitre(jeu.locataire(), jeu.mets().pouding(), "Pouding", jeu.mets().dessert());
        TypeRepasId souper = new TypeRepasId(UUID.randomUUID());
        inscrire(new SurplusUtilisablesMemoire.Laisse(jeu.jour().minusDays(1), jeu.diner()), jeu.mets().saute(), 4,
                jeu.jour().plusDays(2));
        inscrire(new SurplusUtilisablesMemoire.Laisse(jeu.jour().minusDays(2), souper), jeu.mets().saute(), 3, jeu.jour());
        inscrire(new SurplusUtilisablesMemoire.Laisse(jeu.jour(), jeu.diner()), jeu.mets().pouding(), 5,
                jeu.jour().plusDays(1));
        inscrire(new SurplusUtilisablesMemoire.Laisse(jeu.jour().minusDays(3), jeu.diner()), jeu.mets().pouding(), 2,
                jeu.jour().minusDays(1));
        inscrire(new SurplusUtilisablesMemoire.Laisse(jeu.jour().plusDays(1), jeu.diner()), jeu.mets().saute(), 9,
                jeu.jour().plusDays(2));
        surplus.inscrire(new SurplusUtilisablesMemoire.Inscrit(jeu.locataire(), new SiteId(UUID.randomUUID()),
                new SurplusUtilisablesMemoire.Laisse(jeu.jour().minusDays(1), jeu.diner()), jeu.mets().saute(), BigDecimal.valueOf(7),
                jeu.jour().plusDays(1)));
    }

    private void inscrire(SurplusUtilisablesMemoire.Laisse laisse, RecetteId recette, int portions, LocalDate limite) {
        surplus.inscrire(new SurplusUtilisablesMemoire.Inscrit(jeu.locataire(), jeu.site(), laisse, recette, BigDecimal.valueOf(portions),
                limite));
    }

    @Override
    public ParametresQuantitesRepository parametres() {
        return parametres;
    }

    @Override
    public MetsOfferts menus() {
        return menus;
    }

    @Override
    public MetsConnus mets() {
        return mets;
    }

    @Override
    public SurplusUtilisables surplus() {
        return surplus;
    }

    @Override
    public JeuQuantites jeu() {
        return jeu;
    }
}
