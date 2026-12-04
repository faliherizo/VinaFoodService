"""Écrans de pilotage, de structure, de catalogue et de planification (fiches 01 et 03 à 11 de docs/maquettes/ecrans)."""
from composants import (CIBLE, CIBLE_TABLETTE, Toile, alerte, annot, badge, barres_horizontales, bouton, boutons,
                        boutons_droite, carte, case, champ, coque_portable, coque_tablette, indicateur, lien, modale,
                        onglets, pagination, tableau)
from palette import SOMBRE

PORTABLE = 1280


# ── 01 Tableau de bord ───────────────────────────────────────────────────────────────────────────────────────────────


def _tableau_de_bord(nom, theme=None):
    t = Toile(nom, PORTABLE, 1010, "Maquette — Tableau de bord, profil gestionnaire (portable 1280 px)"
              + (", thème sombre" if theme else ""),
              "Indicateurs de la semaine, alertes métier, coût par repas par site et état des sites du jour.",
              **({"theme": theme} if theme else {}))
    c = coque_portable(t, "conseiller", "Tableau de bord", ["Accueil", "Vue d'ensemble", "Tableau de bord"],
                       "Tableau de bord", "Semaine du 30 novembre au 6 décembre 2026 · 4 sites de votre portée")
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["Terrain", "Gestionnaire", "Direction", "Organisation"], 1)
    annot(t, x + l - 14, y - 34, 1)
    w = (l - 3 * 16) / 4
    indicateur(t, x, y, w, 116, "Coût moyen par repas", "14,82 $", "Budget 15,20 $ · −2,5 %")
    indicateur(t, x + (w + 16), y, w, 116, "Présences prévues", "612", "Aujourd'hui · écart 7 j : 3,1 %")
    indicateur(t, x + 2 * (w + 16), y, w, 116, "Pertes de la semaine", "418 $", "1,9 % des achats")
    indicateur(t, x + 3 * (w + 16), y, w, 116, "Commandes à valider", "3", "Dont 1 en retard", "attention")
    y += 116 + 16
    demi = (l - 16) / 2
    yc = carte(t, x, y, demi, 316, "Alertes", "Seuils fixés par votre organisation")
    annot(t, x + demi - 20, y + 22, 2)
    alertes = [("erreur", "Critique", "Farine tout usage : stock critique, Lac-Vert"),
               ("attention", "Date limite", "Saumon frais : 4 kg à utiliser d'ici demain"),
               ("info", "Surplus", "Riz pilaf 3 kg : réemploi proposé au souper"),
               ("attention", "Écart", "Prix facturé > convenu : Boréal, +6 %")]
    for genre, etat, texte in alertes:
        badge(t, x + 16, yc + 10, etat, genre)
        t.texte(x + 120, yc + 27, texte, "", 14, max_l=demi - 180)
        lien(t, x + demi - 16, yc, "Voir", ancre="end")
        yc += 52
    lien(t, x + 16, yc - 4, "Toutes les alertes (12)")
    yc = carte(t, x + demi + 16, y, demi, 316, "Coût par repas, par site", "Semaine en cours · budget : 15,20 $")
    barres_horizontales(t, x + demi + 32, yc + 6, demi - 32, [
        ("Camp Lac-Vert", 14.10, "14,10 $"), ("Résidence Pointe-Boréale", 15.95, "15,95 $"),
        ("Cafétéria Centre-Nord", 13.40, "13,40 $"), ("Cuisine centrale Nord", 14.80, "14,80 $")], 17, libelle_l=200, hl=40)
    lien(t, x + demi + 32, yc + 172, "Afficher les données du graphique en tableau")
    annot(t, x + l - 20, y + 22, 3)
    y += 316 + 16
    tableau(t, x, y, [("Site", 250, "g"), ("Présences prévues", 160, "d"), ("Production", 160, "g"),
                      ("Réceptions du jour", 170, "g"), ("Tablette", 252, "g")], [
        [("2", "Camp Lac-Vert", "Saveurs du Nord inc."), "148", ("b", "succes", "Prête"), "1 reçue sur 1",
         ("b", "attention", "Hors ligne · 3 en attente")],
        [("2", "Résidence Pointe-Boréale", "Cuisine Boréale ltée"), "212", ("b", "info", "En cours"), "0 sur 1",
         ("b", "succes", "Synchronisée 08:14")],
        [("2", "Cafétéria Centre-Nord", "Saveurs du Nord inc."), "190", ("b", "neutre", "À planifier"), "Aucune",
         ("b", "succes", "Synchronisée 07:58")],
        [("2", "Cuisine centrale Nord", "Saveurs du Nord inc."), "62", ("b", "succes", "Prête"), "2 reçues sur 2",
         ("b", "erreur", "1 conflit")]], hl=56, legende="Sites aujourd'hui")
    return t


def tableau_de_bord():
    return _tableau_de_bord("01-tableau-de-bord-portable")


def tableau_de_bord_sombre():
    return _tableau_de_bord("01-tableau-de-bord-portable-sombre", SOMBRE)


# ── 03 Structure : sites et lieux de stockage, organisations partenaires ─────────────────────────────────────────────


def sites():
    t = Toile("03-sites-et-lieux-portable", PORTABLE, 820, "Maquette — Sites et lieux de stockage (portable 1280 px)",
              "Écran existant (VF-01a, VF-01d) : actions, liste paginée des sites avec région, fuseau, capacité, période et état ; « Modifier » tant que le site n'est pas fermé.")
    c = coque_portable(t, "admin", "Sites et lieux de stockage", ["Accueil", "Structure", "Sites et lieux de stockage"],
                       "Sites et lieux de stockage", "Où l'on nourrit les travailleurs : régions, sites et lieux de stockage")
    x, y, l = c["x"], c["y"] + 8, c["l"]
    boutons(t, x, y, [("Nouveau site", "p"), ("Régions", "s"), ("Paramètres", "s")])
    y += CIBLE + 20
    y = tableau(t, x, y, [("Site", 150, "g"), ("Type", 120, "g"), ("Région, fuseau et capacité", 216, "g"),
                          ("Période d'activité", 140, "g"), ("État", 76, "g"), ("Actions", 292, "g")], [
        [("2", "CAMP-LV", "Camp Lac-Vert"), "Camp", ("2", "Nord · 180 couverts", "America/Toronto"), ("2", "Depuis le", "2026-01-05"),
         ("b", "succes", "Actif"), ("btns", [("Modifier", "s"), ("Lieux", "s"), ("Fermer", "d")])],
        [("2", "RES-PB", "Résidence Boréale"), "Résidence", ("2", "Nord · 240 couverts", "America/Toronto"),
         ("2", "Depuis le", "2026-02-01"), ("b", "succes", "Actif"), ("btns", [("Modifier", "s"), ("Lieux", "s"), ("Fermer", "d")])],
        [("2", "CAF-CN", "Cafétéria Centre"), "Cafétéria", ("2", "Centre · 220 couverts", "America/Toronto"),
         ("2", "Depuis le", "2026-03-15"), ("b", "succes", "Actif"), ("btns", [("Modifier", "s"), ("Lieux", "s"), ("Fermer", "d")])],
        [("2", "CC-NORD", "Cuisine centrale Nord"), "Cuisine", ("2", "Nord", "Capacité non précisée"),
         ("2", "Jusqu'au", "2026-12-31 (exclu)"), ("b", "neutre", "Inactif"), ("btns", [("Lieux", "s")])]], hl=60)
    pagination(t, x, y + 16, "Page 1 de 1")
    annot(t, x + 1, c["y"] - 6, 1)
    return t


def organisations():
    t = Toile("03-organisations-portable", PORTABLE, 900, "Maquette — Organisations partenaires et affectations (portable)",
              "Prestataires et fournisseurs du tenant, et affectations d'un prestataire aux sites, datées.")
    c = coque_portable(t, "admin", "Organisations partenaires", ["Accueil", "Structure", "Organisations partenaires"],
                       "Organisations partenaires", "Prestataires de services alimentaires et fournisseurs de denrées")
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["Prestataires (2)", "Fournisseurs (3)"], 0)
    boutons(t, x, y, [("Nouvelle organisation", "p")])
    y += CIBLE + 16
    y = tableau(t, x, y, [("Organisation", 420, "g"), ("Nature", 200, "g"), ("Sites desservis", 372, "g")], [
        [("2", "SAVEURS-NORD — Saveurs du Nord inc.", "Numéro externe : NEQ fictif 1170000001"), "Prestataire",
         ("btns", [("Affectations de SAVEURS-NORD", "s")])],
        [("2", "CUISINE-BOREALE — Cuisine Boréale ltée", "Numéro externe : NEQ fictif 1170000002"), "Prestataire",
         ("btns", [("Affectations de CUISINE-BOREALE", "s")])]],
        hl=56)
    y += 24
    yc = carte(t, x, y, l, 330, "Affectations de Saveurs du Nord inc.",
               "Une affectation désigne un site que le prestataire dessert, pour une période")
    boutons_droite(t, x + l - 16, y + 14, [("Affecter à un site", "p")])
    annot(t, x + l - 200, y + 36, 1)
    tableau(t, x + 16, yc + 4, [("Site", 300, "g"), ("Du", 150, "g"), ("Au (exclu)", 150, "g"), ("État", 130, "g"),
                                ("Actions", 230, "g")], [
        ["CAMP-LV — Camp Lac-Vert", "2027-01-05", "Sans fin prévue", ("b", "info", "À venir"), ("btns", [("Terminer", "d")])],
        ["CAF-CN — Cafétéria Centre-Nord", "2026-03-15", "Sans fin prévue", ("b", "succes", "En cours"),
         ("btns", [("Terminer", "d")])],
        ["CUIS-N — Cuisine centrale Nord", "2026-01-05", "2026-12-01", ("b", "neutre", "Terminée"), ""]],
        hl=56)
    t.texte(x + 16, y + 310, "Deux affectations d'un même prestataire au même site ne se chevauchent pas ; la fin se fixe une fois.", "s", 13)
    return t


# ── 04 Catalogue des denrées ─────────────────────────────────────────────────────────────────────────────────────────


def catalogue():
    t = Toile("04-catalogue-portable", PORTABLE, 880, "Maquette — Catalogue des denrées (portable 1280 px)",
              "Recherche et filtres, liste paginée des denrées avec catégorie, unité, fournisseurs, prix courant et allergènes.")
    c = coque_portable(t, "conseiller", "Catalogue des denrées", ["Accueil", "Approvisionnement", "Catalogue des denrées"],
                       "Catalogue des denrées", "Ingrédients purs et produits consommables, communs à tous les sites",
                       actions=[("Nouvelle denrée", "p"), ("Importer", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    champ(t, x, y, 300, "Rechercher", "farine", aide="Nom, code produit ou code fournisseur")
    champ(t, x + 316, y, 200, "Catégorie", "Toutes", "liste")
    champ(t, x + 532, y, 200, "Allergène", "Tous", "liste")
    case(t, x + 748, y + 22, "Sans prix seulement")
    y += 96
    y = tableau(t, x, y, [("Code", 100, "g"), ("Denrée", 220, "g"), ("Catégorie", 150, "g"), ("Unité", 90, "g"),
                          ("Fournisseurs", 120, "d"), ("Prix courant", 140, "d"), ("Allergènes", 172, "g")], [
        ["FAR-001", ("l", "Farine tout usage"), "Céréales", "kg", "2", "1,18 $ / kg", ("b", "neutre", "Gluten")],
        ["FAR-014", ("l", "Farine de blé entier"), "Céréales", "kg", "1", "1,64 $ / kg", ("b", "neutre", "Gluten")],
        ["FAR-020", ("l", "Farine de riz"), "Céréales", "kg", "1", ("b", "erreur", "Sans prix"), "—"],
        ["MEL-003", ("l", "Mélange à crêpes"), "Produits préparés", "sac 10 kg", "1", "24,90 $ / sac",
         ("b", "neutre", "Gluten, œuf, lait")],
        ["FAR-031", ("l", "Fécule de maïs"), "Épicerie", "kg", "3", "2,05 $ / kg", "—"]], hl=52,
        legende="5 denrées trouvées")
    pagination(t, x, y + 16, "Page 1 de 1")
    annot(t, x + 800, c["y"] + 8, 1)
    annot(t, x + 640, y - 132, 2)
    return t


def fiche_denree():
    t = Toile("04-fiche-denree-portable", PORTABLE, 900, "Maquette — Fiche d'une denrée, valeurs nutritives (portable)",
              "Onglets général, valeurs nutritives, fournisseurs et articles, conversions d'unités ; nutrition par 100 g.")
    c = coque_portable(t, "conseiller", "Catalogue des denrées",
                       ["Accueil", "Approvisionnement", "Catalogue des denrées", "Farine tout usage"],
                       "Farine tout usage", "FAR-001 · Céréales · unité principale : kg",
                       actions=[("Modifier", "s"), ("Retirer du catalogue", "d")])
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["Général", "Valeurs nutritives", "Fournisseurs et articles", "Conversions d'unités"], 1)
    demi = (l - 16) / 2
    yc = carte(t, x, y, demi, 470, "Valeurs nutritives", "Base : par 100 g (tableau nord-américain)")
    tableau(t, x + 16, yc, [("Élément", 260, "g"), ("Quantité", 100, "d"), ("% VQ", 88, "d")], [
        ["Énergie", "364 kcal", "—"], ["Lipides", "1,0 g", "1 %"], ["Glucides", "76,3 g", "—"],
        ["Fibres", "2,7 g", "10 %"], ["Sucres", "0,3 g", "0 %"], ["Protéines", "10,3 g", "—"], ["Sodium", "2 mg", "0 %"]], hl=44)
    yc = carte(t, x + demi + 16, y, demi, 230, "Allergènes et intolérances", "Référentiel du tenant")
    bx = x + demi + 32
    for nom_allergene in ("Gluten", "Blé"):
        bx += badge(t, bx, yc + 4, nom_allergene, "neutre") + 8
    t.texte(x + demi + 32, yc + 56, "Peut contenir : soja (trace déclarée par le fournisseur)", "", 14)
    lien(t, x + demi + 32, yc + 74, "Modifier les allergènes")
    yc = carte(t, x + demi + 16, y + 246, demi, 224, "Source des valeurs", None)
    t.texte(x + demi + 32, yc + 18, "Fiche technique du fournisseur, reçue le 2026-11-12.", "", 14)
    t.texte(x + demi + 32, yc + 44, "Les recettes qui emploient cette denrée recalculent", "s", 13.5)
    t.texte(x + demi + 32, yc + 64, "leur valeur nutritive à l'enregistrement.", "s", 13.5)
    lien(t, x + demi + 32, yc + 82, "Voir les 14 recettes qui l'emploient")
    annot(t, x + demi - 20, y + 22, 1)
    return t


# ── 05 Prix fournisseurs et contrats ─────────────────────────────────────────────────────────────────────────────────


def prix():
    t = Toile("05-prix-et-contrats-portable", PORTABLE, 900, "Maquette — Prix fournisseurs et contrats (portable 1280 px)",
              "Listes de prix par fournisseur et par période, chargement de fichier, quarantaine des variations suspectes.")
    c = coque_portable(t, "conseiller", "Prix et contrats", ["Accueil", "Approvisionnement", "Prix et contrats"],
                       "Prix et contrats d'approvisionnement", "Un prix s'ajoute pour une période ; il ne s'écrase jamais")
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["Listes de prix", "Contrats d'approvisionnement", "Quarantaine (12)"], 0)
    alerte(t, x, y, l, 64, "Attention : 12 lignes en quarantaine",
           "Distribution Alimentaire Boréal, liste du 2026-12-07 : variation de plus de 25 % sur 12 articles. À examiner.")
    lien(t, x + l - 16, y + 10, "Examiner", ancre="end")
    y += 80
    yc = carte(t, x, y, l, 150, "Charger une liste de prix", "Fichier CSV ou tableur selon le gabarit ; les API passent par les connecteurs")
    champ(t, x + 16, yc, 270, "Fournisseur", "Primeurs Laurentides", "liste", requis=True)
    champ(t, x + 302, yc, 220, "En vigueur le", "2026-12-14", "date", requis=True)
    champ(t, x + 538, yc, 210, "Fichier", "liste-12-14.csv")
    bouton(t, x + 764, yc + 22, "Charger et contrôler", "p")
    y += 166
    y = tableau(t, x, y, [("Fournisseur", 250, "g"), ("En vigueur", 170, "g"), ("Source", 110, "g"), ("Lignes", 90, "d"),
                          ("État", 200, "g"), ("Actions", 172, "g")], [
        ["Distribution Alimentaire Boréal", "Dès le 2026-12-07", "API", "1 240", ("b", "attention", "12 en quarantaine"),
         ("btn", "Examiner")],
        ["Distribution Alimentaire Boréal", "2026-11-02 → 12-06", "API", "1 236", ("b", "neutre", "Remplacée"),
         ("btn", "Consulter")],
        ["Primeurs Laurentides", "Dès le 2026-11-30", "Fichier", "318", ("b", "succes", "Appliquée"),
         ("btn", "Consulter")],
        ["Boucherie Nordique", "Dès le 2026-11-16", "Fichier", "142", ("b", "succes", "Appliquée"), ("btn", "Consulter")]],
        hl=56, legende="Listes de prix")
    pagination(t, x, y + 16, "Page 1 de 3")
    annot(t, x + l - 100, c["y"] + 72, 1)
    return t


# ── 06 Recettes ──────────────────────────────────────────────────────────────────────────────────────────────────────


def bottin():
    t = Toile("06-bottin-recettes-portable", PORTABLE, 880, "Maquette — Bottin de recettes (portable 1280 px)",
              "Liste paginée des mets : une seule recette active par mets, version, type, portions, coût et intervalle.")
    c = coque_portable(t, "conseiller", "Bottin de recettes", ["Accueil", "Planification", "Bottin de recettes"],
                       "Bottin de recettes", "Une seule recette active par mets ; les autres versions restent consultables",
                       actions=[("Nouvelle recette", "p"), ("Nouveau gabarit", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    champ(t, x, y, 280, "Rechercher un mets", "")
    champ(t, x + 296, y, 190, "Type de plat", "Plat principal", "liste")
    champ(t, x + 502, y, 190, "Allergène exclu", "Aucun", "liste")
    champ(t, x + 708, y, 150, "État", "Tous", "liste")
    y += 96
    y = tableau(t, x, y, [("Mets", 210, "g"), ("Version", 80, "c"), ("Type de plat", 120, "g"), ("Portions", 80, "d"),
                          ("Coût / portion", 120, "d"), ("Intervalle", 120, "g"), ("Allergènes", 120, "g"),
                          ("État", 142, "g")], [
        [("l", "Pâté chinois"), "v3", "Casserole", "50", "2,14 $", ("b", "neutre", "Neutre"), "Lait", ("b", "succes", "Active")],
        [("l", "Saumon, sauce à l'aneth"), "v2", "Grillade", "40", "4,62 $", ("b", "attention", "Plus cher"), "Poisson, lait",
         ("b", "succes", "Active")],
        [("l", "Chili végé"), "v1", "Santé", "60", "1,38 $", ("b", "info", "Moins cher"), "—", ("b", "succes", "Active")],
        [("l", "Poulet rôti aux herbes"), "v4", "Grillade", "48", "3,10 $", ("b", "neutre", "Neutre"), "—",
         ("b", "info", "v5 proposée")],
        [("l", "Bol protéiné (gabarit)"), "v1", "Santé", "30", "1,90 à 2,80 $", ("b", "neutre", "Variable"), "Selon choix",
         ("b", "succes", "Active")]], hl=52, legende="38 mets")
    pagination(t, x, y + 16, "Page 1 de 4")
    annot(t, x + l - 14, y - 5 * 52 - 20, 1)
    annot(t, x + 190, y - 26, 2)
    return t


def fiche_recette():
    t = Toile("06-fiche-recette-portable", PORTABLE, 1120, "Maquette — Fiche recette et mise à l'échelle (portable 1280 px)",
              "Ingrédients mis à l'échelle, composante substituable, rendement, coût, allergènes calculés, ustensile, photo, "
              "étapes, cuisson et maintien de la qualité.")
    c = coque_portable(t, "conseiller", "Bottin de recettes", ["Accueil", "Planification", "Bottin de recettes", "Pâté chinois"],
                       "Pâté chinois — version 3", "Casserole · plat principal · active depuis le 2026-10-01",
                       actions=[("Nouvelle version", "p"), ("Historique", "s"), ("Imprimer", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    badge(t, x + 330, 104, "Active", "succes")
    gauche = 640
    yc = carte(t, x, y, gauche, 150, "Mise à l'échelle", "Portions de base : 50 · rendement attendu : 92 %")
    champ(t, x + 16, yc + 4, 200, "Portions à produire", "148")
    t.texte(x + 236, yc + 56, "Facteur × 2,96", "", 15, True)
    t.texte(x + 380, yc + 56, "Coût du lot : 316,72 $", "", 15)
    annot(t, x + gauche - 20, y + 22, 1)
    y2 = y + 166
    y2 = tableau(t, x, y2, [("Ingrédient", 270, "g"), ("Base (50)", 100, "d"), ("À produire (148)", 150, "d"),
                            ("Coût", 120, "d")], [
        [("2", "Protéine : bœuf haché mi-maigre", "Substituable : porc haché, lentilles"), "6,0 kg", "17,8 kg",
         "201,64 $"],
        ["Pommes de terre à purée", "9,0 kg", "26,6 kg", "31,92 $"],
        ["Maïs en crème", "4,2 kg", "12,4 kg", "29,76 $"],
        ["Lait 2 %", "1,5 L", "4,4 L", "8,36 $"],
        ["Beurre non salé", "0,6 kg", "1,8 kg", "17,10 $"],
        ["Oignons jaunes", "1,2 kg", "3,6 kg", "6,48 $"]], hl=50, legende="Ingrédients")
    annot(t, x + gauche - 20, y + 180, 2)
    yd = y2 + 16
    yc = carte(t, x, yd, gauche, 300, "Préparation", "Cuisson : four 180 °C, 45 min · lot de 50 : 2 plaques de 2 po")
    etapes = ["1. Cuire le bœuf et les oignons ; égoutter.", "2. Préparer la purée avec le lait et le beurre.",
              "3. Monter : bœuf, maïs, purée ; lisser.", "4. Cuire 45 min à 180 °C, jusqu'à 74 °C à cœur."]
    for i, etape in enumerate(etapes):
        t.texte(x + 16, yc + 14 + i * 28, etape, "", 15)
    t.texte(x + 16, yc + 140, "Maintien de la qualité", "", 15, True)
    t.texte(x + 16, yc + 164, "Maintenir à 60 °C ou plus ; servir dans les 2 heures ;", "", 14)
    t.texte(x + 16, yc + 186, "refroidir à 4 °C en moins de 6 heures pour un surplus.", "", 14)
    dx, dl = x + gauche + 16, l - gauche - 16
    yc = carte(t, dx, y, dl, 300, "Photo de présentation", "1 de 2")
    t.rect(dx + 16, yc, dl - 32, 170, "photo", 6)
    t.texte(dx + dl / 2, yc + 90, "Portion servie, assiette de 10 po", "s", 14, False, "middle")
    boutons(t, dx + 16, yc + 182, [("Photo précédente", "s"), ("Suivante", "s")], taille=14)
    yc = carte(t, dx, y + 316, dl, 160, "Allergènes calculés", "Déduits des ingrédients ; non modifiables")
    badge(t, dx + 16, yc + 4, "Lait", "neutre")
    t.texte(dx + 16, yc + 56, "Aucune trace déclarée.", "s", 14)
    yc = carte(t, dx, y + 492, dl, 150, "Portion et service")
    t.texte(dx + 16, yc + 12, "Portion : 320 g", "", 15)
    t.texte(dx + 16, yc + 38, "Ustensile : cuillère portionneuse n° 8", "", 15)
    t.texte(dx + 16, yc + 64, "Coût par portion : 2,14 $ (Neutre)", "", 15, True)
    yc = carte(t, dx, y + 658, dl, 150, "Proposition du chef", None)
    t.texte(dx + 16, yc + 14, "M. Tremblay propose une v4 : moins de", "", 14)
    t.texte(dx + 16, yc + 36, "beurre, purée au lait 1 %.", "", 14)
    lien(t, dx + 16, yc + 50, "Examiner la proposition")
    return t


def recette_tablette():
    t = Toile("06-recette-en-cuisine-tablette", 768, 1024, "Maquette — Recette en cuisine, mise à l'échelle (tablette 768 px)",
              "Recette lue en cuisine pour 148 portions, hors ligne, étapes à cocher, quantités en grand.")
    c = coque_tablette(t, "Pâté chinois — 148 portions", ["Ma journée", "Dîner", "Pâté chinois"], "hors_ligne",
                       "3 saisies en attente · recettes du cycle téléchargées le 3 déc. à 06:42",
                       "Recette v3 · facteur × 2,96 · four 180 °C, 45 min")
    x, y, l = c["x"], c["y"], c["l"]
    boutons(t, x, y, [("− 10 portions", "s"), ("+ 10 portions", "s"), ("Revenir à 148", "s")], h=CIBLE_TABLETTE)
    y += CIBLE_TABLETTE + 16
    y = tableau(t, x, y, [("Ingrédient", 330, "g"), ("Quantité", 190, "d"), ("Préparé", 200, "c")], [
        ["Bœuf haché mi-maigre", ("g", "17,8 kg"), ("case", True)], ["Oignons jaunes", ("g", "3,6 kg"), ("case", True)],
        ["Pommes de terre à purée", ("g", "26,6 kg"), ("case", False)], ["Maïs en crème", ("g", "12,4 kg"), ("case", False)],
        ["Lait 2 %", ("g", "4,4 L"), ("case", False)], ["Beurre non salé", ("g", "1,8 kg"), ("case", False)]],
        hl=CIBLE_TABLETTE, taille=17)
    y += 16
    yc = carte(t, x, y, l, 300, "Étapes")
    etapes = [("Cuire le bœuf et les oignons ; égoutter.", True), ("Préparer la purée avec le lait et le beurre.", False),
              ("Monter : bœuf, maïs, purée ; lisser.", False), ("Cuire 45 min à 180 °C, jusqu'à 74 °C à cœur.", False)]
    for i, (etape, faite) in enumerate(etapes):
        case(t, x + 16, yc + i * 56, f"{i + 1}. {etape}", faite, 17)
    t.texte(x + 16, yc + 236, "Maintien : 60 °C ou plus, servir dans les 2 heures.", "", 16, True)
    annot(t, x + l - 20, c["y"] + 10, 1)
    return t


# ── 07 Coût de revient ───────────────────────────────────────────────────────────────────────────────────────────────


def cout():
    t = Toile("07-cout-de-revient-portable", PORTABLE, 860, "Maquette — Coût de revient (portable 1280 px)",
              "Coût par recette et par portion selon le site et son fournisseur ; intervalles de coût ; ingrédients sans prix.")
    c = coque_portable(t, "conseiller", "Coût de revient", ["Accueil", "Planification", "Coût de revient"],
                       "Coût de revient", "Le fournisseur du site détermine le prix de chaque ingrédient")
    x, y, l = c["x"], c["y"], c["l"]
    champ(t, x, y, 260, "Site", "Camp Lac-Vert", "liste")
    champ(t, x + 276, y, 180, "Prix en vigueur le", "2026-12-03", "date")
    champ(t, x + 472, y, 220, "Type de plat", "Plat principal", "liste")
    bouton(t, x + 708, y + 22, "Recalculer", "s")
    y += 84
    alerte(t, x, y, l, 64, "Attention : 2 recettes ont des ingrédients sans prix",
           "Leur coût est partiel et marqué comme tel ; il n'entre dans aucun classement par intervalle.")
    y += 80
    y = tableau(t, x, y, [("Recette", 250, "g"), ("Coût de la recette", 160, "d"), ("Portions", 90, "d"),
                          ("Coût / portion", 140, "d"), ("Intervalle", 140, "g"), ("Sans prix", 212, "g")], [
        [("l", "Pâté chinois (v3)"), "107,00 $", "50", ("g", "2,14 $"), ("b", "neutre", "Neutre"), "—"],
        [("l", "Saumon, sauce à l'aneth (v2)"), "184,80 $", "40", ("g", "4,62 $"), ("b", "attention", "Plus cher"), "—"],
        [("l", "Chili végé (v1)"), "82,80 $", "60", ("g", "1,38 $"), ("b", "info", "Moins cher"), "—"],
        [("l", "Pain de viande (v2)"), "≥ 96,50 $", "50", ("g", "≥ 1,93 $"), ("b", "erreur", "Partiel"),
         ("b", "erreur", "Farine de riz")],
        [("l", "Tourtière (v1)"), "≥ 130,00 $", "48", ("g", "≥ 2,71 $"), ("b", "erreur", "Partiel"),
         ("b", "erreur", "Épices à tourtière")]], hl=52, legende="Plats principaux — Camp Lac-Vert")
    y += 16
    yc = carte(t, x, y, l, 110, "Intervalles de coût des plats principaux", "Bornes fixées par l'organisation")
    t.texte(x + 16, yc + 16, "Moins cher : sous 2,00 $   ·   Neutre : de 2,00 $ à 3,50 $   ·   Plus cher : 3,50 $ et plus", "", 15)
    lien(t, x + l - 16, yc - 40, "Modifier les bornes", ancre="end")
    annot(t, x + 600, c["y"] + 94, 1)
    return t


# ── 08 Contingents, cédules et présences ────────────────────────────────────────────────────────────────────────────


def contingents():
    t = Toile("08-contingents-presences-portable", PORTABLE, 900, "Maquette — Contingents, cédules et présences (portable)",
              "Contingents d'un site et leur horaire, calendrier de présence sur 14 jours (P présent, tiret absent), présences.")
    c = coque_portable(t, "conseiller", "Contingents et présences", ["Accueil", "Planification", "Contingents et présences"],
                       "Contingents et présences", "Camp Lac-Vert · les cédules alimentent le cycle de menus et la prévision")
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["Contingents", "Calendrier de présence", "Présences prévues et réelles"], 1)
    boutons(t, x, y, [("Nouveau contingent", "p"), ("Importer une cédule", "s")])
    boutons_droite(t, x + l, y, [("14 jours précédents", "s"), ("14 jours suivants", "s")])
    y += CIBLE + 16
    jours = [f"{j}" for j in range(1, 15)]
    colonnes = [("Contingent", 222, "g"), ("Horaire", 80, "c")] + [(j, 49, "c") for j in jours]
    cedules = [("Forage — équipe A", "Entreprise A", "14-7", [1] * 10 + [0] * 4, 64),
               ("Forage — équipe B", "Entreprise A", "14-7", [0] * 4 + [1] * 10, 64),
               ("Arpentage", "Entreprise B", "10-4", [1] * 6 + [0] * 4 + [1] * 4, 18),
               ("Entretien du camp", "Donneur d'ordre", "21-7", [1] * 14, 12)]
    lignes = []
    for nom, organisation, horaire, presence, effectif in cedules:
        lignes.append([("2", nom, f"{organisation} · {effectif} pers."), horaire] +
                      [("b", "info", "P") if p else ("s", "—") for p in presence])
    y = tableau(t, x, y, colonnes, lignes, hl=56, taille=13,
                legende="Calendrier de présence — 1er au 14 décembre 2026 (P : présent ; — : absent)")
    total = ["Personnes prévues", ""] + [str(sum(cd[4] for cd in cedules if cd[3][i])) for i in range(14)]
    y = tableau(t, x, y, colonnes, [[("g", total[0]), ""] + [("g", v) for v in total[2:]]], hl=48, taille=13,
                entete=False)
    y += 16
    alerte(t, x, y, l, 64, "Journée d'exception le 6 décembre : souper « Bar à pâtes »",
           "Convenue pour le site ; le cycle de menus l'intègre sans la compter dans la non-répétition.", "info")
    annot(t, x + l - 14, c["y"] + 124, 1)
    return t


# ── 09 Cycles et menus ───────────────────────────────────────────────────────────────────────────────────────────────


def cycle():
    t = Toile("09-cycle-de-menus-portable", PORTABLE, 1000, "Maquette — Cycle de menus d'un site (portable 1280 px)",
              "Grille jours × repas du cycle, journée d'exception, violation de règle signalée, contrôles et coût prévisionnel.")
    c = coque_portable(t, "conseiller", "Cycles et menus", ["Accueil", "Planification", "Cycles et menus"],
                       "Cycle hiver 2027 — Camp Lac-Vert", "21 jours, calé sur l'horaire 14-7 · version 2 · en préparation",
                       actions=[("Soumettre à la validation", "p"), ("Coût prévisionnel", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    badge(t, x + 448, 106, "Brouillon", "neutre")
    boutons(t, x, y, [("Jours précédents", "s"), ("Jours suivants", "s")])
    t.texte(x + 330, y + 28, "Jours 1 à 7 sur 21", "", 15, True)
    case(t, x + 520, y, "Afficher les coûts par plat")
    y += CIBLE + 16
    tete, col = 112, (l - 112) / 7
    t.rect(x, y, l, 40, "surface")
    t.texte(x + 8, y + 25, "Repas", "", 13.5, True)
    for j in range(7):
        t.texte(x + tete + j * col + 8, y + 25, f"Jour {j + 1}", "", 13.5, True)
    y += 40
    menus = {
        "Déjeuner": [["Œufs brouillés", "Gruau", "Fruits"], ["Crêpes", "Yogourt"], ["Omelette", "Muffins"],
                     ["Œufs, bacon", "Céréales"], ["Pain doré", "Fruits"], ["Œufs brouillés", "Gruau"], ["Crêpes", "Fruits"]],
        "Dîner": [["Pâté chinois", "Chili végé", "Salade César"], ["Poulet rôti", "Lasagne", "Bol santé"],
                  ["Poulet rôti", "Vol-au-vent", "Potage"], ["Saumon aneth", "Tourtière", "Bol santé"],
                  ["Pain de viande", "Chili végé", "Salade"], ["Burgers", "Soupe-repas", "Bol santé"],
                  ["Porc effiloché", "Pâtes pesto", "Salade"]],
        "Souper": [["Rôti de bœuf", "Tofu Tao", "Riz"], ["Saumon aneth", "Pâté chinois", "Salade"],
                   ["Côtelettes porc", "Cari végé", "Riz"], ["Spaghetti", "Poulet BBQ", "Salade"],
                   ["Steak", "Pâtes au thon", "Potage"], ["Bar à pâtes", "Exception"],
                   ["Dinde rôtie", "Chili végé", "Salade"]],
    }
    hauteur = 112
    for repas, jours in menus.items():
        t.texte(x + 8, y + 26, repas, "", 14, True)
        for j, plats in enumerate(jours):
            cx = x + tete + j * col
            if repas == "Dîner" and j == 2:
                t.rect(cx + 3, y + 3, col - 6, hauteur - 6, "champ-er", 4)
            if repas == "Souper" and j == 5:
                t.rect(cx + 3, y + 3, col - 6, hauteur - 6, "f-info", 4)
            for k, plat in enumerate(plats):
                t.texte(cx + 10, y + 24 + k * 22, plat, "c-info" if repas == "Souper" and j == 5 and k == 1 else "", 13,
                        k == 0 and not (repas == "Souper" and j == 5 and k == 1), max_l=col - 22)
            if repas == "Dîner" and j == 2:
                t.texte(cx + 10, y + 96, "Non conforme", "er", 12, True, max_l=col - 16)
            if repas == "Dîner" and j == 1:
                t.texte(cx + 10, y + 96, "Plus cher : 1", "s", 12, max_l=col - 16)
        y += hauteur
        t.ligne(x, y, x + l, y)
    annot(t, x + tete + 2 * col + col - 14, y - 2 * hauteur + 14, 1)
    annot(t, x + tete + 5 * col + col - 14, y - hauteur + 14, 2)
    y += 16
    demi = (l - 16) / 2
    yc = carte(t, x, y, demi, 230, "Contrôles du cycle", "Règles de composition actives pour ce site")
    controles = [("erreur", "Bloquant", "Non-redondance : jour 3, dîner (poulet ×2)"),
                 ("succes", "Conforme", "Harmonie des accompagnements"),
                 ("succes", "Conforme", "Équilibre de coût (1 « plus cher » max.)"),
                 ("attention", "Avertissement", "Répétition : saumon aux jours 2 et 4")]
    for i, (genre, etat, texte) in enumerate(controles):
        badge(t, x + 16, yc + i * 40, etat, genre)
        t.texte(x + 140, yc + 17 + i * 40, texte, "", 14, max_l=demi - 160)
    yc = carte(t, x + demi + 16, y, demi, 230, "Coût prévisionnel", "Prix en vigueur au 2026-12-03, présences prévues")
    t.texte(x + demi + 32, yc + 24, "14,64 $ par repas", "ti", 26, True)
    t.texte(x + demi + 32, yc + 54, "Budget du site : 15,20 $ (écart −3,7 %)", "", 15)
    t.texte(x + demi + 32, yc + 80, "Cycle complet : 129 870 $ pour 8 870 repas", "", 15)
    lien(t, x + demi + 32, yc + 96, "Détail par jour et par repas")
    annot(t, x + demi - 20, y + 22, 3)
    return t


def regles():
    t = Toile("09-regles-de-composition-portable", PORTABLE, 860, "Maquette — Règles de composition des menus (portable)",
              "Stratégies de composition activées et paramétrées par le tenant, sévérité, portée, intervalles de coût.")
    c = coque_portable(t, "conseiller", "Règles de composition", ["Accueil", "Planification", "Règles de composition"],
                       "Règles de composition des menus", "Stratégies offertes par le logiciel ; paramètres et portée choisis par l'organisation")
    x, y, l = c["x"], c["y"], c["l"]
    boutons(t, x, y, [("Ajouter une règle", "p")])
    y += CIBLE + 16
    y = tableau(t, x, y, [("Règle (stratégie)", 220, "g"), ("Paramètres", 330, "g"), ("Portée", 130, "g"),
                          ("Sévérité", 130, "g"), ("Active", 70, "c"), ("", 112, "g")], [
        [("g", "Non-redondance"), "Famille « base protéique », même repas", "Tous les sites", ("b", "erreur", "Bloquante"),
         ("case", True), ("btn", "Modifier")],
        [("g", "Harmonie"), "Accords plat-féculent (référentiel)", "Tous les sites", ("b", "attention", "Avertissement"),
         ("case", True), ("btn", "Modifier")],
        [("g", "Équilibre de coût"), "Au plus 1 plat « Plus cher » par repas", "Tous les sites", ("b", "erreur", "Bloquante"),
         ("case", True), ("btn", "Modifier")],
        [("g", "Répétition"), "Même plat espacé d'au moins 5 jours", "Camps", ("b", "attention", "Avertissement"),
         ("case", True), ("btn", "Modifier")],
        [("g", "Couverture des types"), "Grillade, casserole, santé au dîner", "Tous les sites",
         ("b", "attention", "Avertissement"), ("case", False), ("btn", "Modifier")]], hl=56)
    y += 16
    yc = carte(t, x, y, l, 170, "Intervalles de coût des plats principaux", "Servent à la règle d'équilibre de coût et au classement")
    champ(t, x + 16, yc, 220, "« Moins cher » sous", "2,00 $")
    champ(t, x + 252, yc, 220, "« Plus cher » à partir de", "3,50 $")
    bouton(t, x + 488, yc + 22, "Enregistrer les bornes", "p")
    t.texte(x + 16, yc + 92, "Chaque modification est versionnée et inscrite au journal de configuration.", "s", 13.5)
    annot(t, x + 200, c["y"] + 62, 1)
    return t


# ── 10 Recommandations et simulation ─────────────────────────────────────────────────────────────────────────────────


def recommandations():
    t = Toile("10-recommandations-simulation-portable", PORTABLE, 1000,
              "Maquette — Recommandations de menus et simulation (portable 1280 px)",
              "Propositions expliquées par leurs facteurs, à accepter ou refuser ; popularité ; simulation d'un scénario.")
    c = coque_portable(t, "conseiller", "Recommandations", ["Accueil", "Planification", "Recommandations"],
                       "Recommandations — cycle hiver 2027", "Camp Lac-Vert · chaque proposition publie ses facteurs")
    x, y, l = c["x"], c["y"], c["l"]
    gauche = 560
    propositions = [
        ("Jour 4, souper : « Pâté chinois » au lieu de « Spaghetti »",
         ["Popularité +12 % (contingent 14-7, hiver)", "Ingrédient commun : bœuf haché déjà commandé", "Coût −0,38 $ par portion"]),
        ("Jour 2, souper : intégrer le surplus de riz pilaf (3 kg)",
         ["Surplus enregistré hier, conservé à 4 °C", "Recette « Riz frit aux légumes »", "Pertes évitées : 11,40 $"]),
    ]
    for titre, facteurs in propositions:
        yc = carte(t, x, y, gauche, 232, titre)
        t.texte(x + 16, yc + 8, "Facteurs", "", 14, True)
        for i, facteur in enumerate(facteurs):
            t.texte(x + 32, yc + 34 + i * 24, "• " + facteur, "", 14, max_l=gauche - 48)
        boutons(t, x + 16, yc + 116, [("Accepter", "p"), ("Refuser", "s"), ("Modifier le choix", "s")])
        y += 232 + 16
    annot(t, x + gauche - 20, c["y"] + 74, 1)
    yc = carte(t, x, y, gauche, 196, "Popularité relative — dîner", "Hiver · contingent 14-7 · 8 dernières semaines")
    barres_horizontales(t, x + 16, yc, gauche - 32, [("Grillade", 41, "41 %"), ("Casserole", 34, "34 %"),
                                                     ("Santé", 25, "25 %")], 50, libelle_l=120, hl=36)
    dx, dl = x + gauche + 16, l - gauche - 16
    yc = carte(t, dx, c["y"], dl, 600, "Simuler un scénario", "Aucune donnée réelle n'est modifiée")
    champ(t, dx + 16, yc, dl - 32, "Scénario", "Arrivée de 40 travailleurs, semaine 2")
    champ(t, dx + 16, yc + 80, (dl - 48) / 2, "Variation des présences", "+40")
    champ(t, dx + 32 + (dl - 48) / 2, yc + 80, (dl - 48) / 2, "Jours du cycle", "8 à 14")
    bouton(t, dx + 16, yc + 172, "Lancer la simulation", "p")
    tableau(t, dx + 16, yc + 236, [("Indicateur", 150, "g"), ("Actuel", 90, "d"), ("Scénario", 90, "d"),
                                   ("Écart", 70, "d")], [
        ["Coût par repas", "14,64 $", "14,21 $", "−2,9 %"], ["Bœuf haché", "52 kg", "68 kg", "+16 kg"],
        ["Inventaire requis", "18 400 $", "21 900 $", "+19 %"], ["Pertes estimées", "1,9 %", "2,4 %", "+0,5 pt"]],
        hl=44, legende="Résultats")
    annot(t, dx + dl - 20, c["y"] + 22, 2)
    return t


# ── 11 Prévisions et quantités recommandées ─────────────────────────────────────────────────────────────────────────


def previsions():
    t = Toile("11-previsions-portable", PORTABLE, 900, "Maquette — Prévisions de présence et quantités (portable)",
              "Prévision par jour et repas avec intervalle, réel et écart ; quantités recommandées par mets ; lien vers les facteurs.")
    c = coque_portable(t, "conseiller", "Prévisions", ["Accueil", "Planification", "Prévisions"],
                       "Prévisions — Camp Lac-Vert", "Stratégie : moyenne pondérée corrigée du biais (v2)")
    x, y, l = c["x"], c["y"], c["l"]
    champ(t, x, y, 240, "Site", "Camp Lac-Vert", "liste")
    champ(t, x + 256, y, 180, "Du", "2026-12-03", "date")
    champ(t, x + 452, y, 180, "Au", "2026-12-05", "date")
    y += 84
    y = tableau(t, x, y, [("Date", 130, "g"), ("Repas", 100, "g"), ("Contingents", 120, "d"), ("Prévision", 110, "d"),
                          ("Intervalle", 120, "d"), ("Réel", 90, "d"), ("Écart", 90, "d"), ("", 232, "g")], [
        ["Jeu. 3 déc.", "Déjeuner", "152", ("g", "139"), "131 à 146", "141", "+1,4 %", ("btn", "Pourquoi ce chiffre ?")],
        ["Jeu. 3 déc.", "Dîner", "152", ("g", "148"), "140 à 156", "—", "—", ("btn", "Pourquoi ce chiffre ?")],
        ["Jeu. 3 déc.", "Souper", "152", ("g", "144"), "136 à 152", "—", "—", ("btn", "Pourquoi ce chiffre ?")],
        ["Ven. 4 déc.", "Dîner", "158", ("g", "151"), "143 à 160", "—", "—", ("btn", "Pourquoi ce chiffre ?")]],
        hl=56, legende="Présences prévues")
    y += 16
    tableau(t, x, y, [("Mets du dîner du 3 déc.", 280, "g"), ("Popularité", 120, "d"), ("Recommandé", 130, "d"),
                      ("Ajusté par le chef", 170, "d"), ("Motif", 292, "g")], [
        ["Pâté chinois", "41 %", "62 portions", "60 portions", "Surplus de purée disponible"],
        ["Saumon, sauce à l'aneth", "33 %", "48 portions", "48 portions", "—"],
        ["Chili végé", "26 %", "38 portions", "30 portions", "Moins de demandes le jeudi"]],
        hl=52, legende="Quantités recommandées")
    annot(t, x + l - 20, c["y"] + 128, 1)
    return t


def previsions_facteurs():
    t = Toile("11-previsions-facteurs-modale", PORTABLE, 900,
              "Maquette — « Pourquoi ce chiffre ? » : facteurs d'une prévision (modale, portable)",
              "Modale qui explique la prévision de 148 personnes : facteurs, poids, sources, stratégie, intervalle, ajustement.")
    coque_portable(t, "conseiller", "Prévisions", ["Accueil", "Planification", "Prévisions"],
                   "Prévisions — Camp Lac-Vert", "Stratégie : moyenne pondérée corrigée du biais (v2)")
    x, y, l = modale(t, 300, 110, 720, 700, "Pourquoi 148 personnes au dîner du 3 décembre ?")
    t.texte(x, y + 10, "Intervalle probable : 140 à 156 · stratégie « moyenne pondérée corrigée du biais », v2", "", 14)
    yt = tableau(t, x, y + 32, [("Facteur", 230, "g"), ("Valeur", 120, "d"), ("Effet", 100, "d"), ("Source", 222, "g")], [
        ["Contingents présents", "152", "base", "Cédules du site"],
        ["Biais historique", "−3,1 %", "−5", "Écarts sur 8 semaines"],
        ["Saison", "hiver", "−1", "Historique du site"],
        ["Météo", "neige forte", "−1", "Service météo, 05:00"],
        ["Événement hors norme", "aucun", "0", "Saisie du conseiller"],
        ["Travaux en cours", "forage", "+3", "Type de travaux du contingent"]], hl=44)
    champ(t, x, yt + 20, 200, "Ajuster la prévision", "150")
    champ(t, x + 216, yt + 20, l - 216, "Motif de l'ajustement", "Visite de 2 inspecteurs", requis=True)
    boutons(t, x, yt + 110, [("Enregistrer l'ajustement", "p"), ("Annuler", "s")])
    t.texte(x, yt + 180, "L'ajustement est tracé et son écart au réel corrige les prévisions suivantes.", "s", 13.5)
    annot(t, x + l - 10, y + 40, 1)
    return t


ECRANS = [tableau_de_bord, tableau_de_bord_sombre, sites, organisations, catalogue, fiche_denree, prix, bottin, fiche_recette,
          recette_tablette, cout, contingents, cycle, regles, recommandations, previsions, previsions_facteurs]
