package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CoutsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.VariantesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import org.junit.jupiter.api.BeforeEach;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

/** La doublure des ports anticorruption du menu respecte les mêmes contrats que les adaptateurs (LSP). */
class BottinMenuFixeTest implements MetsMenuContrat, ReferencesMenuContrat, CoutsMenuContrat, VariantesMenuContrat {

    private final BottinMenuFixe bottin = new BottinMenuFixe();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private JeuMets jeuMets;
    private JeuReferences jeuReferences;
    private JeuCouts jeuCouts;
    private JeuVariantes jeuVariantes;

    @BeforeEach
    void preparerLeBottin() {
        UUID casserole = UUID.randomUUID();
        RecetteId saute = bottin.mets("Sauté", casserole);
        RecetteId pouletCreme = bottin.mets("Poulet à la crème", casserole);
        RecetteId inactif = bottin.metsSansVersionActive();
        jeuMets = new JeuMets(locataire, new MetsVue(pouletCreme.valeur(), "Poulet à la crème", casserole),
                new MetsVue(saute.valeur(), "Sauté", casserole), inactif);
        jeuReferences = new JeuReferences(locataire, bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "DINER", true),
                bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "COLLATION", false));
        bottin.cout(saute, "0.79", false, Optional.empty());
        bottin.cout(pouletCreme, "0.00", true, Optional.empty());
        RecetteId gabarit = bottin.mets("Sauté de protéines", UUID.randomUUID());
        UUID poulet = UUID.randomUUID();
        UUID lait = UUID.randomUUID();
        bottin.gabarit(gabarit, 1, poulet, lait);
        bottin.coutVariante(new MetsServi(gabarit, new VarianteServie(new TreeMap<>(Map.of(1, lait)))), "1.10", false);
        jeuCouts = new JeuCouts(locataire, new SiteId(UUID.randomUUID()), LocalDate.of(2026, 12, 4), saute, pouletCreme, inactif,
                gabarit, lait);
        jeuVariantes = new JeuVariantes(locataire, gabarit, poulet, lait, saute, inactif);
    }

    @Override
    public MetsMenu mets() {
        return bottin;
    }

    @Override
    public JeuMets jeuMets() {
        return jeuMets;
    }

    @Override
    public ReferencesMenu references() {
        return bottin;
    }

    @Override
    public JeuReferences jeuReferences() {
        return jeuReferences;
    }

    @Override
    public CoutsMenu couts() {
        return bottin;
    }

    @Override
    public JeuCouts jeuCouts() {
        return jeuCouts;
    }

    @Override
    public VariantesMenu variantes() {
        return bottin;
    }

    @Override
    public JeuVariantes jeuVariantes() {
        return jeuVariantes;
    }
}
