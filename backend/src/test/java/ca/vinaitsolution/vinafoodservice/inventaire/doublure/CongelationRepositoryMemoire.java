package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.RetraitCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Registre de congélation en mémoire, en ajout seul comme les tables : une inscription ne se modifie pas, elle se retire. */
public class CongelationRepositoryMemoire implements CongelationRepository {

    private final List<Congelation> registre = new ArrayList<>();
    private final List<RetraitCongelation> retraits = new ArrayList<>();

    @Override
    public synchronized void ajouter(Congelation congelation) {
        registre.add(congelation);
    }

    @Override
    public synchronized Optional<Congelation> congelation(LocataireId locataire, CongelationId congelation) {
        return registre.stream().filter(inscrite -> inscrite.ecriture().locataire().equals(locataire) && inscrite.id().equals(congelation))
                .findFirst();
    }

    @Override
    public synchronized void retirer(RetraitCongelation retrait) {
        retraits.add(retrait);
    }

    @Override
    public synchronized BigDecimal retire(LocataireId locataire, CongelationId congelation) {
        return retraits.stream().filter(retrait -> retrait.ecriture().locataire().equals(locataire)
                && retrait.congelation().equals(congelation)).map(RetraitCongelation::quantite).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public synchronized BigDecimal congeleDuSurplus(LocataireId locataire, SurplusId surplus) {
        return registre.stream().filter(inscrite -> inscrite.ecriture().locataire().equals(locataire)
                        && inscrite.produit().surplus().equals(Optional.of(surplus)))
                .map(inscrite -> inscrite.quantite().valeur()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
