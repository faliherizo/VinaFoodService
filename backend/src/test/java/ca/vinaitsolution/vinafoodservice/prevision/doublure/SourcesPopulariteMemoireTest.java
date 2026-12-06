package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PortionsServies;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesMets;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Doublures des sources de la popularité, au même contrat que les adaptateurs. */
class SourcesPopulariteMemoireTest implements SourcesPopulariteContrat {

    private final ParametresPopulariteMemoire parametres = new ParametresPopulariteMemoire();
    private final PortionsServiesMemoire portions = new PortionsServiesMemoire();
    private final TypesMetsMemoire types = new TypesMetsMemoire();
    private final JeuSources jeu = new JeuSources(new LocataireId(UUID.randomUUID()), new SiteId(UUID.randomUUID()),
            LocalDate.of(2026, 11, 20), new TypeRepasId(UUID.randomUUID()), new TypeRepasId(UUID.randomUUID()),
            new Mets(new RecetteId(UUID.randomUUID()), new TypePlatId(UUID.randomUUID()), new RecetteId(UUID.randomUUID()),
                    new TypePlatId(UUID.randomUUID()), new RecetteId(UUID.randomUUID())));

    SourcesPopulariteMemoireTest() {
        servir(jeu.site(), new PortionServieVue(jeu.jour(), jeu.diner(), jeu.mets().saute(), BigDecimal.valueOf(31)));
        servir(jeu.site(), new PortionServieVue(jeu.jour(), jeu.diner(), jeu.mets().pouding(), BigDecimal.valueOf(19)));
        servir(jeu.site(), new PortionServieVue(jeu.jour(), jeu.souper(), jeu.mets().saute(), BigDecimal.valueOf(20)));
        servir(jeu.site(), new PortionServieVue(jeu.jour().plusDays(1), jeu.diner(), jeu.mets().saute(), BigDecimal.TEN));
        servir(new SiteId(UUID.randomUUID()), new PortionServieVue(jeu.jour(), jeu.diner(), jeu.mets().saute(), BigDecimal.valueOf(99)));
        types.typer(jeu.locataire(), jeu.mets().saute(), jeu.mets().casserole())
                .typer(jeu.locataire(), jeu.mets().pouding(), jeu.mets().dessert());
    }

    private void servir(SiteId site, PortionServieVue portion) {
        portions.ajouter(jeu.locataire(), site, portion);
    }

    @Override
    public ParametresPopulariteRepository parametres() {
        return parametres;
    }

    @Override
    public PortionsServies portions() {
        return portions;
    }

    @Override
    public TypesMets types() {
        return types;
    }

    @Override
    public JeuSources jeu() {
        return jeu;
    }
}
