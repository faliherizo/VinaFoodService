package ca.vinaitsolution.vinafoodservice.synchronisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeLotHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.production.application.vue.JourneeHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.SourcesRegistresSite;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Registres d'un site fixes (VF-40) : une journée, un registre de congélation, une denrée et un lieu ; chaque saisie reçue est notée. */
public final class RegistresSiteFixes implements RegistresProductionHorsLigne, CongelationsHorsLigne, LotsHorsLigne {

    public static final UUID LIEU = UUID.randomUUID();
    public static final UUID DENREE = UUID.randomUUID();

    /** Saisies reçues, dans l'ordre. */
    public final List<Object> recues = new ArrayList<>();
    /** Jours de production lus. */
    public final List<LocalDate> joursLus = new ArrayList<>();

    public SourcesRegistresSite sources() {
        return new SourcesRegistresSite((locataire, site) -> List.of(new LieuStockageVue(LIEU, UUID.fromString(site), "CONG-1",
                "Congélateur 1", Optional.empty())), this, this, this);
    }

    @Override
    public JourneeHorsLigneVue journee(LocataireId locataire, String siteId, LocalDate jour) {
        joursLus.add(jour);
        return new JourneeHorsLigneVue(jour, List.of(), List.of(), 10);
    }

    @Override
    public void enregistrerProduction(LocataireId locataire, Production production, Acteur auteur) {
        recues.add(production);
    }

    @Override
    public void enregistrerSurplus(LocataireId locataire, Surplus surplus, Acteur auteur) {
        recues.add(surplus);
    }

    @Override
    public CongelationHorsLigneVue registre(LocataireId locataire, String siteId) {
        return new CongelationHorsLigneVue(List.of(), List.of(), List.of());
    }

    @Override
    public void congeler(LocataireId locataire, Congelation congelation, Acteur auteur) {
        recues.add(congelation);
    }

    @Override
    public void sortir(LocataireId locataire, Sortie sortie, Acteur auteur) {
        recues.add(sortie);
    }

    @Override
    public List<DenreeLotHorsLigneVue> denrees(LocataireId locataire, String siteId) {
        return List.of(new DenreeLotHorsLigneVue(DENREE, "Farine", UUID.randomUUID()));
    }

    @Override
    public void inscrire(LocataireId locataire, Lot lot, Acteur auteur) {
        recues.add(lot);
    }
}
