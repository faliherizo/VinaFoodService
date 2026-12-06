package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MetsMenuContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

/** Mets du bottin vus du menu sur PostgreSQL réel (port publié {@code CompositionsRecettes}), même contrat que la doublure. */
class MetsMenuAdaptateurTest extends IntegrationPostgres implements MetsMenuContrat {

    @Autowired
    private MetsMenu mets;

    private JeuMets jeu;

    @BeforeEach
    void preparerLeBottin() {
        CoutJeuEssai bottin = new CoutJeuEssai(proprietaire()).preparer();
        jeu = new JeuMets(new LocataireId(bottin.locataire), new MetsVue(bottin.pouletCreme, "Poulet à la crème", bottin.casserole),
                new MetsVue(bottin.saute, "Sauté", bottin.casserole), new RecetteId(bottin.crepes));
    }

    @Override
    public MetsMenu mets() {
        return mets;
    }

    @Override
    public JeuMets jeuMets() {
        return jeu;
    }
}
