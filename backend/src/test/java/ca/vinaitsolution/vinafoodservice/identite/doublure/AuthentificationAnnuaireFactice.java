package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.PersonneAnnuaireVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AnnuaireIndisponible;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Doublure de l'annuaire de l'organisme : personnes, mots de passe et groupes ; identifiants ambigus (portés par plusieurs entrées) ;
 * panne simulable ; liaisons et sondes comptées. Respecte {@link AuthentificationAnnuaireContrat}.
 */
public final class AuthentificationAnnuaireFactice implements AuthentificationAnnuaire {

    private record Personne(String motDePasse, Set<String> groupes) {
    }

    private final Map<String, Personne> personnes = new HashMap<>();
    private final Set<String> ambigus = new HashSet<>();
    private boolean estEnPanne;
    private int liaisons;
    private int sondes;
    private Runnable pendantLaLiaison = () -> { };

    /** La personne de cet identifiant, son mot de passe et ses groupes (noms distinctifs). */
    public AuthentificationAnnuaireFactice inscrire(String identifiant, String motDePasse, String... groupes) {
        personnes.put(identifiant, new Personne(motDePasse, Set.of(groupes)));
        return this;
    }

    /** Identifiant porté par plusieurs entrées de l'annuaire : jamais authentifié, quel que soit le mot de passe. */
    public AuthentificationAnnuaireFactice inscrireAmbigu(String identifiant) {
        ambigus.add(identifiant);
        return this;
    }

    /** Retire ou ajoute des groupes : ceux-ci remplacent les groupes de la personne. */
    public void changerGroupes(String identifiant, String... groupes) {
        personnes.computeIfPresent(identifiant, (cle, personne) -> new Personne(personne.motDePasse(), Set.of(groupes)));
    }

    /** Ce qu'une autre requête fait pendant la liaison (concurrence simulée). */
    public void pendantLaLiaison(Runnable action) {
        pendantLaLiaison = action;
    }

    public void tomberEnPanne() {
        estEnPanne = true;
    }

    public void retablir() {
        estEnPanne = false;
    }

    public int liaisons() {
        return liaisons;
    }

    public int sondes() {
        return sondes;
    }

    @Override
    public void verifierDisponibilite(LocataireId locataire, ParametresAnnuaire.Configuration configuration) {
        sondes++;
        if (estEnPanne) {
            throw new AnnuaireIndisponible();
        }
    }

    @Override
    public Optional<PersonneAnnuaireVue> authentifier(LocataireId locataire, ParametresAnnuaire.Configuration configuration,
                                                      SujetUtilisateur identifiant, MotDePasse motDePasse) {
        liaisons++;
        pendantLaLiaison.run();
        if (estEnPanne) {
            throw new AnnuaireIndisponible();
        }
        if (ambigus.contains(identifiant.valeur())) {
            return Optional.empty();
        }
        return Optional.ofNullable(personnes.get(identifiant.valeur())).filter(personne -> personne.motDePasse().equals(motDePasse.reveler()))
                .map(personne -> new PersonneAnnuaireVue(new NomDistinctif("uid=" + identifiant.valeur() + "," + AnnuaireFabrique.BASE),
                        personne.groupes().stream().map(NomDistinctif::new).collect(Collectors.toSet())));
    }
}
