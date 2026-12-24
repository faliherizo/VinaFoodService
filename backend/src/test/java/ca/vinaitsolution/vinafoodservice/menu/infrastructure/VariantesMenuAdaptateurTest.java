package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.menu.application.port.VariantesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.VariantesMenuContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Variantes servies vues du menu sur PostgreSQL réel (VF-89) : le port publié du bottin relit le gabarit actif du jeu de VF-88 ;
 * même contrat que la doublure.
 */
class VariantesMenuAdaptateurTest extends IntegrationPostgres implements VariantesMenuContrat {

    @Autowired
    private VariantesMenu variantes;

    private CoutJeuEssai jeu;

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer().gabarit();
    }

    @Override
    public VariantesMenu variantes() {
        return variantes;
    }

    @Override
    public JeuVariantes jeuVariantes() {
        return new JeuVariantes(new LocataireId(jeu.locataire), new RecetteId(jeu.gabarit), jeu.poulet, jeu.lait, new RecetteId(jeu.saute),
                new RecetteId(jeu.crepes));
    }
}
