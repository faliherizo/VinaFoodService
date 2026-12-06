package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CompositionsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PortionsServiesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SurplusMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.time.LocalDate;
import java.util.UUID;

/** Les doublures fixes des sources des recommandations respectent le contrat des couches anticorruption. */
class SourcesRecommandationFixesTest implements SourcesRecommandationContrat {

    private final SourcesRecommandationFixes sources = new SourcesRecommandationFixes();
    private final Jeu jeu;

    SourcesRecommandationFixesTest() {
        UUID casserole = UUID.randomUUID();
        Denrees denrees = new Denrees(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        Mets mets = new Mets(sources.mets("Sauté", casserole, denrees.poulet(), denrees.lait()),
                sources.mets("Poulet à la crème", casserole, denrees.poulet(), denrees.lait(), denrees.farine()),
                sources.mets("Pouding", UUID.randomUUID(), denrees.lait()), new RecetteId(UUID.randomUUID()));
        jeu = new Jeu(new LocataireId(UUID.randomUUID()), new SiteId(UUID.randomUUID()), new SiteId(UUID.randomUUID()),
                new TypePlatId(casserole), mets, denrees);
    }

    @Override
    public CompositionsMenu compositions() {
        return sources;
    }

    @Override
    public SurplusMenu surplus() {
        return sources;
    }

    @Override
    public PortionsServiesMenu portions() {
        return sources;
    }

    @Override
    public Jeu jeu() {
        return jeu;
    }

    @Override
    public UUID inscrireSurplus(SiteId site, RecetteId recette, LocalDate jour, LocalDate limite) {
        return sources.surplus(site, recette, jour, limite);
    }

    @Override
    public void servir(SiteId site, ServiceObserve observe) {
        sources.servi(site, observe);
    }
}
