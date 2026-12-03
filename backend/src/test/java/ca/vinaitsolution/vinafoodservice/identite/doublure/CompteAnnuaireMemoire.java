package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire des comptes d'annuaire et du journal des accès (ADR 0045). */
public final class CompteAnnuaireMemoire implements CompteAnnuaireRepository, JournalAcces {

    private final Map<List<Object>, CompteAnnuaire> comptes = new HashMap<>();
    private final List<EvenementAcces> evenements = new ArrayList<>();

    @Override
    public Optional<CompteAnnuaire> charger(LocataireId locataire, UtilisateurId utilisateur) {
        return Optional.ofNullable(comptes.get(List.of(locataire, utilisateur)))
                .map(compte -> new CompteAnnuaire(compte.locataire(), compte.utilisateur(), compte.etat()));
    }

    @Override
    public Optional<CompteAnnuaire> chargerPourModification(LocataireId locataire, UtilisateurId utilisateur) {
        return charger(locataire, utilisateur);
    }

    @Override
    public void enregistrer(CompteAnnuaire compte) {
        comptes.put(List.of(compte.locataire(), compte.utilisateur()), new CompteAnnuaire(compte.locataire(), compte.utilisateur(),
                compte.etat()));
    }

    @Override
    public void consigner(EvenementAcces evenement) {
        evenements.add(evenement);
    }

    /** Entrées du journal des accès, dans l'ordre. */
    public List<EvenementAcces> evenements() {
        return List.copyOf(evenements);
    }

    /** Natures des entrées du journal, dans l'ordre. */
    public List<EvenementAcces.Nature> natures() {
        return evenements.stream().map(EvenementAcces::nature).toList();
    }
}
