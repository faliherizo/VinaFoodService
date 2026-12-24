package ca.vinaitsolution.vinafoodservice.cout.doublure;

import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Jeu d'essai du coût de revient (valeurs FICTIVES), écrit par le propriétaire de la base hors RLS dans un tenant neuf :
 * <ul>
 *   <li>le site {@link #site} est desservi par « Aliments Sud » ({@link #sud}) et « Distribution Nord » ({@link #nord}) ;
 *   « Hors site » ({@link #horsSite}) ne dessert qu'un autre site ;</li>
 *   <li>poulet (kg) : 89,50 $ la caisse de 18 kg chez Nord (4,9722 $/kg), 52 $ la caisse de 10 kg chez Sud (5,20 $/kg), 10 $ chez
 *   Hors site ; lait (l, convertible en ml) : 21,40 $ la caisse de 16 l chez Nord, 32 $ à partir du 2027-01-01 ; farine (kg) : un
 *   seul article, retiré, bien qu'il ait un prix ;</li>
 *   <li>« Sauté » (type {@link #casserole}, 10 portions, 1,5 kg de poulet, 300 ml de lait) : 7,86 $, 0,79 $ la portion ;
 *   « Poulet à la crème » (casserole, 10 portions, + 0,06 kg de farine) : partiel, 8,13 $ ; « Pouding » (type {@link #dessert},
 *   2 unités de lait inconvertibles) : partiel, 0 $ ; « Crêpes » : brouillon seulement.</li>
 * </ul>
 */
public final class CoutJeuEssai {

    public static final LocalDate JOUR = LocalDate.of(2026, 12, 4);
    public static final LocalDate APRES_HAUSSE = LocalDate.of(2027, 1, 2);
    private static final LocalDate DEBUT_PRIX = LocalDate.of(2026, 11, 2);
    private static final LocalDate HAUSSE = LocalDate.of(2027, 1, 1);

    public final UUID locataire = UUID.randomUUID();
    public final UUID site = UUID.randomUUID();
    public final UUID autreSite = UUID.randomUUID();
    public final UUID siteSansContrat = UUID.randomUUID();
    public final UUID nord = UUID.randomUUID();
    public final UUID sud = UUID.randomUUID();
    public final UUID horsSite = UUID.randomUUID();
    public final UUID poulet = UUID.randomUUID();
    public final UUID lait = UUID.randomUUID();
    public final UUID farine = UUID.randomUUID();
    public final UUID kg = UUID.randomUUID();
    public final UUID litre = UUID.randomUUID();
    public final UUID ml = UUID.randomUUID();
    public final UUID unite = UUID.randomUUID();
    public final UUID casserole = UUID.randomUUID();
    public final UUID dessert = UUID.randomUUID();
    public final UUID saute = UUID.randomUUID();
    public final UUID pouletCreme = UUID.randomUUID();
    public final UUID pouding = UUID.randomUUID();
    public final UUID crepes = UUID.randomUUID();
    public final UUID gabarit = UUID.randomUUID();
    public final UUID pouletNord = UUID.randomUUID();
    public final UUID pouletSud = UUID.randomUUID();
    public final UUID laitNord = UUID.randomUUID();
    public final UUID farineRetiree = UUID.randomUUID();
    private final JdbcClient base;

    public CoutJeuEssai(JdbcClient proprietaire) {
        this.base = proprietaire;
    }

    /** Écrit tout le jeu ; rend ce jeu pour chaîner. */
    public CoutJeuEssai preparer() {
        sites();
        fournisseurs();
        denrees();
        prix();
        recettes();
        return this;
    }

    /** Le site desservi, l'autre site (desservi par « Hors site ») et un site du tenant qu'aucun contrat ne dessert. */
    private void sites() {
        site(site, "CAMP");
        site(autreSite, "AILLEURS");
        site(siteSansContrat, "CHANTIER");
    }

    private void site(UUID id, String code) {
        base.sql("INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du, fuseau) VALUES (:t, :id, :code, :code, "
                + "DATE '2020-01-01', 'America/Toronto')").param("t", locataire).param("id", id).param("code", code).update();
    }

    private void fournisseurs() {
        fournisseur(nord, "NORD", "Distribution Nord", site);
        fournisseur(sud, "SUD", "Aliments Sud", site);
        fournisseur(horsSite, "AILLEURS", "Hors site", autreSite);
    }

    private void fournisseur(UUID id, String code, String nom, UUID dessert) {
        base.sql("INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom) VALUES (:t, :id, 'FOURNISSEUR', :code, :nom)")
                .param("t", locataire).param("id", id).param("code", code).param("nom", nom).update();
        UUID contrat = UUID.randomUUID();
        base.sql("""
                INSERT INTO tarification.contrat (locataire_id, id, fournisseur_id, numero, debut, fin, cree_par, cree_le, modifie_par,
                                                  modifie_le)
                VALUES (:t, :id, :f, :numero, DATE '2026-01-01', DATE '2027-12-31', 'essai', now(), 'essai', now())
                """).param("t", locataire).param("id", contrat).param("f", id).param("numero", "CA-" + code).update();
        base.sql("INSERT INTO tarification.site_contrat (locataire_id, contrat_id, site_id) VALUES (:t, :c, :s)")
                .param("t", locataire).param("c", contrat).param("s", dessert).update();
    }

    private void denrees() {
        denree(poulet, "PRO-1", "Poitrine de poulet", kg);
        denree(lait, "LAI-2", "Lait 2 %", litre);
        denree(farine, "EPI-3", "Farine tout usage", kg);
        base.sql("INSERT INTO catalogue.conversion_unite (locataire_id, denree_id, unite_id, facteur) VALUES (:t, :d, :u, 0.001)")
                .param("t", locataire).param("d", lait).param("u", ml).update();
        article(new Article(pouletNord, poulet, nord, "N-44120"), new BigDecimal("18"));
        article(new Article(pouletSud, poulet, sud, "S-100"), new BigDecimal("10"));
        article(new Article(laitNord, lait, nord, "N-20410"), new BigDecimal("16"));
        article(new Article(UUID.randomUUID(), poulet, horsSite, "A-1"), new BigDecimal("18"));
        article(new Article(farineRetiree, farine, nord, "N-RETIRE"), BigDecimal.ONE);
        base.sql("UPDATE catalogue.article_fournisseur SET est_actif = FALSE WHERE locataire_id = :t AND code_produit = 'N-RETIRE'")
                .param("t", locataire).update();
    }

    private void denree(UUID id, String code, String nom, UUID unitePrincipale) {
        base.sql("""
                INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, modifie_par)
                VALUES (:t, :id, :code, :nom, :t, :u, 'essai')
                """).param("t", locataire).param("id", id).param("code", code).param("nom", nom).param("u", unitePrincipale).update();
    }

    /** Article d'un fournisseur pour une denrée, sous un code produit. */
    private record Article(UUID id, UUID denree, UUID fournisseur, String code) {
    }

    private void article(Article article, BigDecimal facteur) {
        base.sql("""
                INSERT INTO catalogue.article_fournisseur (locataire_id, id, denree_id, fournisseur_id, code_produit, format,
                                                          unite_commande_id, facteur, est_actif)
                VALUES (:t, :id, :d, :f, :code, :format, :t, :facteur, TRUE)
                """).param("t", locataire).param("id", article.id()).param("d", article.denree()).param("f", article.fournisseur())
                .param("code", article.code()).param("format", "Caisse de " + facteur.toPlainString()).param("facteur", facteur)
                .update();
    }

    private void prix() {
        UUID listeNord = liste(nord, DEBUT_PRIX);
        prix(new LignePrix(listeNord, 1, pouletNord, poulet), "89.50");
        prix(new LignePrix(listeNord, 2, laitNord, lait), "21.40");
        prix(new LignePrix(listeNord, 3, farineRetiree, farine), "1.00");
        prix(new LignePrix(liste(sud, DEBUT_PRIX), 1, pouletSud, poulet), "52.00");
        UUID ailleurs = liste(horsSite, DEBUT_PRIX);
        base.sql("""
                SELECT id FROM catalogue.article_fournisseur WHERE locataire_id = :t AND fournisseur_id = :f
                """).param("t", locataire).param("f", horsSite).query(UUID.class).list()
                .forEach(article -> prix(new LignePrix(ailleurs, 1, article, poulet), "10.00"));
        prix(new LignePrix(liste(nord, HAUSSE), 1, laitNord, lait), "32.00");
    }

    private UUID liste(UUID fournisseur, LocalDate enVigueur) {
        UUID id = UUID.randomUUID();
        base.sql("""
                INSERT INTO tarification.liste_prix (locataire_id, id, fournisseur_id, en_vigueur_le, source, etat, nombre_lignes,
                                                     en_quarantaine, en_erreur, charge_par, charge_le, version, modifie_par, modifie_le)
                VALUES (:t, :id, :f, :jour, 'FICHIER', 'APPLIQUEE', 2, 0, 0, 'essai', now(), 0, 'essai', now())
                """).param("t", locataire).param("id", id).param("f", fournisseur).param("jour", enVigueur).update();
        return id;
    }

    /** Ligne d'une liste de prix : la liste, son numéro, l'article et sa denrée. */
    private record LignePrix(UUID liste, int numero, UUID article, UUID denree) {
    }

    private void prix(LignePrix ligne, String montant) {
        base.sql("""
                INSERT INTO tarification.ligne_liste_prix (locataire_id, liste_id, numero, code_produit, prix_saisi, article_id, denree_id,
                                                           designation, format, prix, statut)
                VALUES (:t, :l, :n, 'CODE', :saisi, :a, :d, 'Désignation', 'Format', :prix, 'APPLIQUEE')
                """).param("t", locataire).param("l", ligne.liste()).param("n", ligne.numero()).param("saisi", montant)
                .param("a", ligne.article()).param("d", ligne.denree()).param("prix", new BigDecimal(montant)).update();
        base.sql("""
                INSERT INTO tarification.prix (locataire_id, id, article_id, fournisseur_id, denree_id, montant, en_vigueur_le, source,
                                               liste_id, numero_ligne, cree_par, cree_le)
                SELECT l.locataire_id, gen_random_uuid(), :a, l.fournisseur_id, :d, :prix, l.en_vigueur_le, 'FICHIER', l.id, :n, 'essai',
                       now()
                FROM tarification.liste_prix l WHERE l.locataire_id = :t AND l.id = :l
                """).param("t", locataire).param("l", ligne.liste()).param("n", ligne.numero()).param("a", ligne.article())
                .param("d", ligne.denree()).param("prix", new BigDecimal(montant)).update();
    }

    private void recettes() {
        recette(saute, "Sauté", casserole);
        ingredient(saute, 1, new Quantite(poulet, "1.5", kg));
        ingredient(saute, 2, new Quantite(lait, "300", ml));
        recette(pouletCreme, "Poulet à la crème", casserole);
        ingredient(pouletCreme, 1, new Quantite(poulet, "1.5", kg));
        ingredient(pouletCreme, 2, new Quantite(lait, "500", ml));
        ingredient(pouletCreme, 3, new Quantite(farine, "0.06", kg));
        recette(pouding, "Pouding", dessert);
        ingredient(pouding, 1, new Quantite(lait, "2", unite));
        recette(crepes, "Crêpes", dessert);
        ingredient(crepes, 1, new Quantite(farine, "0.25", kg));
        base.sql("UPDATE recette.version_recette SET etat = 'ACTIVE', activee_le = now() WHERE locataire_id = :t AND recette_id IN (:r)")
                .param("t", locataire).param("r", List.of(saute, pouletCreme, pouding)).update();
    }

    /**
     * VF-88 : gabarit actif « Sauté de protéines » (10 portions, casserole) — 1,5 kg de poulet, remplaçable par 2 L de lait (offre de
     * Nord) ou par 0,5 kg de farine (sans offre active au site). À appeler après {@link #preparer()}.
     */
    public CoutJeuEssai gabarit() {
        recette(gabarit, "Sauté de protéines", casserole);
        ingredient(gabarit, 1, new Quantite(poulet, "1.5", kg));
        substitut(gabarit, 1, new Quantite(lait, "2", litre));
        substitut(gabarit, 2, new Quantite(farine, "0.5", kg));
        base.sql("UPDATE recette.version_recette SET etat = 'ACTIVE', activee_le = now() WHERE locataire_id = :t AND recette_id = :r")
                .param("t", locataire).param("r", gabarit).update();
        return this;
    }

    private void substitut(UUID recette, int ordre, Quantite quantite) {
        base.sql("""
                INSERT INTO recette.substitut (locataire_id, recette_id, numero_version, rang, ordre, denree_id, quantite, unite_id)
                VALUES (:t, :r, 1, 1, :ordre, :d, :q, :u)
                """).param("t", locataire).param("r", recette).param("ordre", ordre).param("d", quantite.denree())
                .param("q", new BigDecimal(quantite.valeur())).param("u", quantite.unite()).update();
    }

    /** VF-88 : devise de tenue du tenant fixée par la finance (VF-44), lue par le coût au travers du port publié. */
    public CoutJeuEssai deviseDeTenue(String code) {
        base.sql("""
                INSERT INTO finance.parametres (locataire_id, version, modifie_par, modifie_le, devise_tenue)
                VALUES (:t, 1, 'essai', now(), :devise)
                """).param("t", locataire).param("devise", code).update();
        return this;
    }

    private void recette(UUID id, String nom, UUID typePlat) {
        base.sql("""
                INSERT INTO recette.recette (locataire_id, id, nom, nom_normalise, type_plat_id, version, modifie_par, modifie_le, cree_le)
                VALUES (:t, :id, :nom, lower(:nom), :type, 0, 'essai', now(), now())
                """).param("t", locataire).param("id", id).param("nom", nom).param("type", typePlat).update();
        base.sql("""
                INSERT INTO recette.version_recette (locataire_id, recette_id, numero, etat, portions_base, creee_le)
                VALUES (:t, :id, 1, 'BROUILLON', 10, now())
                """).param("t", locataire).param("id", id).update();
    }

    /** Denrée d'un ingrédient, sa quantité et son unité de saisie. */
    private record Quantite(UUID denree, String valeur, UUID unite) {
    }

    private void ingredient(UUID recette, int rang, Quantite quantite) {
        base.sql("""
                INSERT INTO recette.ingredient (locataire_id, recette_id, numero_version, rang, denree_id, quantite, unite_id)
                VALUES (:t, :r, 1, :rang, :d, :q, :u)
                """).param("t", locataire).param("r", recette).param("rang", rang).param("d", quantite.denree())
                .param("q", new BigDecimal(quantite.valeur())).param("u", quantite.unite()).update();
    }
}
