"""Écrans de gestion : prix facturés, budgets, transferts, espace résident, rapports, fournisseur, administration, journaux
(fiches 17 à 24 de docs/maquettes/ecrans)."""
from composants import (CIBLE, Toile, alerte, annot, badge, barres_comparees, barres_horizontales, bouton, boutons,
                        boutons_droite, carte, case, champ, coque_portable, coque_telephone, indicateur, lien, modale,
                        onglets, pagination, radio, tableau)

PORTABLE, TELEPHONE, HAUTEUR_TELEPHONE = 1280, 390, 844


# ── 17 Contrôle des prix facturés ────────────────────────────────────────────────────────────────────────────────────


def prix_factures():
    t = Toile("17-controle-prix-factures-portable", PORTABLE, 900, "Maquette — Contrôle hebdomadaire des prix facturés (portable)",
              "Lignes de facture comparées aux prix convenus du contrat, écarts en dollars et en pourcentage, demandes de "
              "crédit ou de charge.")
    c = coque_portable(t, "conseiller", "Prix facturés", ["Accueil", "Finances", "Prix facturés"],
                       "Contrôle des prix facturés", "Semaine du 23 au 29 novembre 2026 · prix convenus aux contrats d'approvisionnement",
                       actions=[("Exporter", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    champ(t, x, y, 240, "Semaine", "2026-11-23 au 29", "liste")
    champ(t, x + 256, y, 280, "Fournisseur", "Tous", "liste")
    case(t, x + 552, y + 22, "Écarts seulement", True)
    y += 84
    w = (l - 2 * 16) / 3
    indicateur(t, x, y, w, 104, "Factures contrôlées", "14")
    indicateur(t, x + w + 16, y, w, 104, "Lignes en écart", "5", "Seuil : 1 % ou 5 $", None)
    indicateur(t, x + 2 * (w + 16), y, w, 104, "Montant en écart", "1 284,50 $")
    y += 120
    y = tableau(t, x, y, [("Facture", 110, "g"), ("Fournisseur", 175, "g"), ("Article", 137, "g"), ("Convenu", 100, "d"),
                          ("Facturé", 100, "d"), ("Qté", 70, "d"), ("Écart", 100, "d"), ("Suite", 200, "g")], [
        ["F-77812", "Distribution Boréal", "Saumon frais", "19,80 $", "21,00 $", "40 kg", ("g", "+48,00 $"),
         ("btn", "Demander un crédit")],
        ["F-77812", "Distribution Boréal", "Beurre non salé", "9,50 $", "9,95 $", "60 kg", ("g", "+27,00 $"),
         ("b", "info", "Crédit demandé")],
        ["F-77830", "Boucherie Nordique", "Bœuf haché", "11,32 $", "12,10 $", "300 kg", ("g", "+234,00 $"),
         ("b", "succes", "Crédit accordé")],
        ["F-77841", "Primeurs Laurentides", "Laitue romaine", "2,10 $", "1,95 $", "30 u.", ("g", "−4,50 $"),
         ("b", "neutre", "Sous le seuil")],
        ["F-77856", "Distribution Boréal", "Farine tout usage", "1,18 $", "1,18 $", "20 kg", "0,00 $",
         ("b", "attention", "Livré 20, facturé 40")]], hl=56)
    pagination(t, x, y + 16, "Page 1 de 1")
    annot(t, x + l - 14, y - 5 * 56 - 54, 1)
    return t


# ── 18 Budgets et information financière ─────────────────────────────────────────────────────────────────────────────


def budgets():
    t = Toile("18-budgets-finances-portable", PORTABLE, 980, "Maquette — Budgets et information financière (portable)",
              "Budget prévu et réel, engagements, comptes à payer par site et prestataire ; prévisionnel hebdomadaire "
              "contre réel en barres appariées doublées de valeurs.")
    c = coque_portable(t, "conseiller", "Budgets", ["Accueil", "Finances", "Budgets"], "Budgets et information financière",
                       "Exercice 2027 · données comptables reçues le 2026-12-02 (connecteur financier)",
                       actions=[("Exporter", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    champ(t, x, y, 200, "Exercice", "2027", "liste")
    champ(t, x + 216, y, 240, "Site", "Tous mes sites", "liste")
    champ(t, x + 472, y, 240, "Prestataire", "Tous", "liste")
    champ(t, x + 728, y, 200, "Fréquence", "Hebdomadaire", "liste")
    y += 84
    w = (l - 3 * 16) / 4
    indicateur(t, x, y, w, 104, "Budget annuel", "3,42 M$")
    indicateur(t, x + w + 16, y, w, 104, "Réel à ce jour", "1,96 M$", "57 % · 58 % de l'année")
    indicateur(t, x + 2 * (w + 16), y, w, 104, "Engagements", "212 400 $")
    indicateur(t, x + 3 * (w + 16), y, w, 104, "Comptes à payer", "86 950 $")
    y += 120
    yc = carte(t, x, y, l, 250, "Prévisionnel hebdomadaire et réel — tous les sites", "En milliers de dollars")
    semaines = ["S44", "S45", "S46", "S47", "S48", "S49"]
    barres_comparees(t, x + 24, yc, l - 48, 120, semaines, [[64, 66, 65, 70, 68, 67], [62, 67, 63, 73, 66, None]], 80,
                     ["Prévisionnel (plein)", "Réel (contour)"])
    lien(t, x + l - 16, y + 10, "Afficher en tableau", ancre="end")
    y += 266
    tableau(t, x, y, [("Site", 210, "g"), ("Prestataire", 180, "g"), ("Budget", 120, "d"), ("Réel", 120, "d"),
                      ("Engagé", 110, "d"), ("À payer", 110, "d"), ("Écart", 142, "d")], [
        ["Camp Lac-Vert", "Saveurs du Nord", "1 020 000 $", "571 000 $", "64 000 $", "21 400 $", ("b", "succes", "−2,1 %")],
        ["Résidence Pointe-Boréale", "Cuisine Boréale", "1 180 000 $", "702 000 $", "71 000 $", "38 100 $",
         ("b", "attention", "+4,3 %")],
        ["Cafétéria Centre-Nord", "Saveurs du Nord", "860 000 $", "488 000 $", "52 400 $", "19 250 $", ("b", "succes", "−0,8 %")]],
        hl=52)
    annot(t, x + l - 14, c["y"] - 6, 1)
    return t


# ── 19 Transferts intersites ─────────────────────────────────────────────────────────────────────────────────────────


def transferts():
    t = Toile("19-transferts-intersites-portable", PORTABLE, 860, "Maquette — Transactions intersites (portable 1280 px)",
              "Transferts de denrées et production centralisée entre sites, valeur, charge interne au site bénéficiaire.")
    c = coque_portable(t, "chef", "Transferts intersites", ["Accueil", "Site au quotidien", "Transferts intersites"],
                       "Transactions intersites", "Chaque transfert sort de l'inventaire d'origine et charge le site bénéficiaire",
                       site="Site : Cuisine centrale Nord", actions=[("Nouveau transfert", "p")])
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["Envoyés", "Reçus", "À approuver (1)"], 0)
    y = tableau(t, x, y, [("Transfert", 120, "g"), ("Vers", 200, "g"), ("Contenu", 250, "g"), ("Valeur", 110, "d"),
                          ("Charge interne", 140, "d"), ("État", 172, "g")], [
        ["T-0318", "Camp Lac-Vert", ("2", "Production centralisée", "Sauce à spaghetti, 40 L"), "186,00 $", "186,00 $",
         ("b", "succes", "Reçu")],
        ["T-0319", "Résidence Pointe-Boréale", ("2", "Transfert de denrées", "Farine tout usage, 20 kg"), "23,60 $", "23,60 $",
         ("b", "info", "En transit")],
        ["T-0320", "Cafétéria Centre-Nord", ("2", "Production centralisée", "Muffins, 240 unités"), "151,20 $", "151,20 $",
         ("b", "attention", "À approuver")]], hl=60)
    pagination(t, x, y + 16, "Page 1 de 1")
    y += CIBLE + 40
    alerte(t, x, y, l, 64, "Le conseiller approuve les transferts au-delà de 500 $ (seuil de l'organisation)",
           "La réception par le site bénéficiaire confirme les quantités et déclenche la charge interne.", "info")
    annot(t, x + l - 14, c["y"] + 76, 1)
    return t


# ── 20 Espace résident et service de traiteur ────────────────────────────────────────────────────────────────────────


def menu_du_jour():
    t = Toile("20-menu-du-jour-telephone", TELEPHONE, HAUTEUR_TELEPHONE, "Maquette — Menu du jour du résident (téléphone 390 px)",
              "Menu du jour par repas avec type de plat et allergènes écrits, navigation d'un jour à l'autre.")
    c = coque_telephone(t, "Menu du jour", "Camp Lac-Vert · jeudi 3 décembre")
    x, y, l = c["x"], c["y"], c["l"]
    largeur = (l - 12) / 2
    bouton(t, x, y, "Jour précédent", "s", l=largeur)
    bouton(t, x + largeur + 12, y, "Jour suivant", "s", l=largeur)
    y += CIBLE + 12
    y += onglets(t, x, y, l, ["Déjeuner", "Dîner", "Souper"], 1)
    plats = [("Pâté chinois", "Casserole", ["Lait"]), ("Saumon, sauce à l'aneth", "Grillade", ["Poisson", "Lait"]),
             ("Chili végé", "Santé", []), ("Potage aux carottes", "Soupe", ["Céleri"])]
    for nom, genre, allergenes in plats:
        t.rect(x, y, l, 104, "carte", 8)
        t.texte(x + 16, y + 30, nom, "", 17, True, max_l=l - 32)
        t.texte(x + 16, y + 54, genre, "s", 14)
        bx = x + 16
        if allergenes:
            t.texte(bx, y + 84, "Allergènes :", "", 13.5)
            bx += 86
            for a in allergenes:
                bx += badge(t, bx, y + 68, a, "neutre") + 8
        else:
            t.texte(bx, y + 84, "Aucun allergène déclaré", "", 13.5)
        y += 116
    annot(t, x + l - 14, c["y"] + 70, 1)
    lien(t, x, y, "Demander un service de traiteur")
    return t


def traiteur_demande():
    t = Toile("20-traiteur-demande-telephone", TELEPHONE, 1000,
              "Maquette — Demande de service de traiteur (téléphone 390 px)",
              "Formulaire en une colonne : type de service, date, heure, nombre de personnes, lieu, restrictions alimentaires.")
    c = coque_telephone(t, "Service de traiteur", "Nouvelle demande · Camp Lac-Vert")
    x, y, l = c["x"], c["y"], c["l"]
    for etiquette, valeur, genre, requis, aide in [
            ("Type de service", "Pause-café", "liste", True, None),
            ("Date", "2026-12-10", "date", True, None),
            ("Heure", "10:00", "texte", True, "Au moins 72 h à l'avance"),
            ("Nombre de personnes", "18", "texte", True, None),
            ("Lieu", "Salle de réunion B", "texte", True, None),
            ("Restrictions alimentaires", "2 sans gluten", "texte", False, "Allergies et intolérances")]:
        y += champ(t, x, y, l, etiquette, valeur, genre, aide=aide, requis=requis) + 16
    annot(t, x + l - 14, c["y"] + 6, 1)
    bouton(t, x, y + 4, "Envoyer la demande", "p", l=l)
    bouton(t, x, y + 4 + CIBLE + 12, "Annuler", "s", l=l)
    return t


def traiteur_mes_demandes():
    t = Toile("20-traiteur-mes-demandes-telephone", TELEPHONE, HAUTEUR_TELEPHONE,
              "Maquette — Mes demandes de traiteur (téléphone 390 px)",
              "Liste des demandes du résident avec leur état écrit et le motif d'un refus.")
    c = coque_telephone(t, "Mes demandes", "Service de traiteur")
    x, y, l = c["x"], c["y"], c["l"]
    bouton(t, x, y, "Nouvelle demande", "p", l=l)
    y += CIBLE + 16
    demandes = [("Pause-café · 18 pers.", "10 déc. à 10:00 · salle B", "En examen", "info", None),
                ("Gâteau d'anniversaire", "5 déc. · 30 portions", "Acceptée", "succes", None),
                ("BBQ · 60 pers.", "28 nov. · terrain du camp", "Refusée", "erreur", "Motif : délai trop court (72 h)")]
    for titre, detail, etat, genre, motif in demandes:
        h = 128 if motif else 104
        t.rect(x, y, l, h, "carte", 8)
        t.texte(x + 16, y + 30, titre, "", 16, True, max_l=l - 32)
        t.texte(x + 16, y + 54, detail, "s", 14)
        badge(t, x + 16, y + 66, etat, genre)
        if motif:
            t.texte(x + 16, y + 114, motif, "", 14)
        y += h + 12
    pagination(t, x, y + 4, "1 de 1")
    annot(t, x + l - 14, c["y"] + 76, 1)
    return t


def traiteur_examen():
    t = Toile("20-traiteur-examen-portable", PORTABLE, 860, "Maquette — Examen des demandes de traiteur, chef (portable)",
              "Demandes du site à examiner ; une demande acceptée crée une production et une sortie d'inventaire.")
    c = coque_portable(t, "chef", "Demandes de traiteur", ["Accueil", "Site au quotidien", "Demandes de traiteur"],
                       "Demandes de traiteur", "Camp Lac-Vert · une demande acceptée crée une production et sa sortie d'inventaire",
                       site="Site : Camp Lac-Vert")
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["À examiner (2)", "Acceptées", "Refusées"], 0)
    gauche = 560
    tableau(t, x, y, [("Demande", 230, "g"), ("Date", 140, "g"), ("Personnes", 100, "d"), ("État", 90, "g")], [
        [("2", "Pause-café", "Alex Morin"), "10 déc. 10:00", "18", ("b", "info", "Nouvelle")],
        [("2", "Dîner de travail", "Équipe d'arpentage"), "12 déc. 12:00", "12", ("b", "info", "Nouvelle")]], hl=60)
    dx, dl = x + gauche + 16, l - gauche - 16
    yc = carte(t, dx, y, dl, 440, "Pause-café · 18 personnes", "Alex Morin · demandée le 3 déc. à 09:12")
    for i, ligne in enumerate(["Le 10 décembre à 10:00 · salle de réunion B", "Restrictions : 2 sans gluten",
                               "Proposé : café, thé, muffins, fruits", "Coût estimé : 61,20 $"]):
        t.texte(dx + 16, yc + 14 + i * 26, ligne, "", 15, i == 3, max_l=dl - 32)
    champ(t, dx + 16, yc + 116, dl - 32, "Message au résident", "Confirmé ; livraison à 9 h 45.")
    boutons(t, dx + 16, yc + 200, [("Accepter", "p"), ("Proposer une modification", "s")])
    bouton(t, dx + 16, yc + 256, "Refuser avec un motif", "d")
    annot(t, dx + dl - 20, y + 22, 1)
    return t


# ── 21 Rapports ─────────────────────────────────────────────────────────────────────────────────────────────────────


def rapports():
    t = Toile("21-rapports-portable", PORTABLE, 1000, "Maquette — Rapports de coûts (portable 1280 px)",
              "Paramètres du rapport (période, consolidation, comparaison), graphique doublé de valeurs, attribution des "
              "variations par prix, recette et ingrédient ; exports.")
    c = coque_portable(t, "conseiller", "Rapports", ["Accueil", "Finances", "Rapports"], "Rapports de coûts",
                       "Coût de revient consolidé, comparé entre sites et entre périodes",
                       actions=[("Exporter en CSV", "s"), ("Exporter en PDF", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    champ(t, x, y, 220, "Rapport", "Coût par repas", "liste")
    champ(t, x + 236, y, 190, "Périodicité", "Mensuelle", "liste")
    champ(t, x + 442, y, 160, "Période A", "2026-10", "liste")
    champ(t, x + 618, y, 160, "Période B", "2026-11", "liste")
    champ(t, x + 794, y, 198, "Consolider par", "Site", "liste")
    y += 76
    bouton(t, x, y, "Produire le rapport", "p")
    y += CIBLE + 16
    yc = carte(t, x, y, l, 240, "Coût par repas, novembre 2026", "Comparaison des sites · moyenne de l'organisation : 14,60 $")
    barres_horizontales(t, x + 16, yc + 4, l - 32, [
        ("Camp Lac-Vert", 14.10, "14,10 $"), ("Résidence Pointe-Boréale", 15.95, "15,95 $"),
        ("Cafétéria Centre-Nord", 13.40, "13,40 $"), ("Cuisine centrale Nord", 14.80, "14,80 $")], 17, libelle_l=230, hl=38)
    annot(t, x + l - 20, y + 22, 1)
    y += 256
    tableau(t, x, y, [("Site", 230, "g"), ("Octobre", 110, "d"), ("Novembre", 110, "d"), ("Écart", 100, "d"),
                      ("Dû aux prix", 140, "d"), ("Dû aux recettes", 150, "d"), ("Dû aux ingrédients", 152, "d")], [
        ["Camp Lac-Vert", "13,82 $", "14,10 $", "+0,28 $", "+0,31 $", "−0,05 $", "+0,02 $"],
        ["Résidence Pointe-Boréale", "15,20 $", "15,95 $", "+0,75 $", "+0,22 $", "+0,48 $", "+0,05 $"],
        ["Cafétéria Centre-Nord", "13,55 $", "13,40 $", "−0,15 $", "+0,12 $", "−0,30 $", "+0,03 $"],
        [("g", "Organisation"), ("g", "14,19 $"), ("g", "14,60 $"), ("g", "+0,41 $"), ("g", "+0,22 $"), ("g", "+0,15 $"),
         ("g", "+0,04 $")]], hl=50, legende="Attribution des variations (octobre → novembre)")
    annot(t, x + l - 14, y + 14, 2)
    return t


# ── 22 Espace fournisseur ────────────────────────────────────────────────────────────────────────────────────────────


def fournisseur():
    t = Toile("22-espace-fournisseur-portable", PORTABLE, 900, "Maquette — Espace fournisseur (portable 1280 px)",
              "Bons de commande reçus à confirmer, listes de prix déposées, demandes de crédit ; portée limitée au fournisseur.")
    c = coque_portable(t, "fournisseur", "Mes commandes", ["Accueil", "Espace fournisseur", "Mes commandes"],
                       "Mes commandes", "Distribution Alimentaire Boréal · vous ne voyez que vos articles, vos prix et vos commandes",
                       site=None)
    x, y, l = c["x"], c["y"], c["l"]
    w = (l - 2 * 16) / 3
    indicateur(t, x, y, w, 104, "Bons à confirmer", "2", "Dont 1 pour demain", "attention")
    indicateur(t, x + w + 16, y, w, 104, "Livraisons de la semaine", "3")
    indicateur(t, x + 2 * (w + 16), y, w, 104, "Demandes de crédit ouvertes", "1")
    y += 120
    y = tableau(t, x, y, [("Bon", 130, "g"), ("Site de livraison", 210, "g"), ("Livraison prévue", 150, "g"),
                          ("Montant", 110, "d"), ("État", 130, "g"), ("Actions", 262, "g")], [
        ["C-2026-0142", "Camp Lac-Vert", "2026-12-08", "4 812,40 $", ("b", "attention", "À confirmer"),
         ("btns", [("Confirmer", "p"), ("Voir le bon", "s")])],
        ["C-2026-0145", "Cafétéria Centre-Nord", "2026-12-04", "2 104,90 $", ("b", "attention", "À confirmer"),
         ("btns", [("Confirmer", "p"), ("Voir le bon", "s")])],
        ["C-2026-0131", "Résidence Pointe-Boréale", "2026-12-01", "3 380,00 $", ("b", "succes", "Livrée"),
         ("btns", [("Voir le bon", "s")])]], hl=60, legende="Bons de commande")
    pagination(t, x, y + 16, "Page 1 de 2")
    y += CIBLE + 40
    demi = (l - 16) / 2
    yc = carte(t, x, y, demi, 170, "Mes listes de prix", "Dernière liste appliquée le 2026-12-07 ; 12 lignes en quarantaine")
    boutons(t, x + 16, yc + 8, [("Déposer une liste de prix", "p"), ("Gabarit", "s")])
    t.texte(x + 16, yc + 86, "Échange par API : jeton actif, expire le 2027-03-01", "s", 14)
    yc = carte(t, x + demi + 16, y, demi, 170, "Demandes de crédit", "F-77812 · saumon frais · 48,00 $")
    boutons(t, x + demi + 32, yc + 8, [("Accepter le crédit", "p"), ("Contester", "s")])
    annot(t, x + l - 14, c["y"] + 140, 1)
    return t


# ── 23 Administration ───────────────────────────────────────────────────────────────────────────────────────────────


def referentiels():
    t = Toile("23-referentiels-portable", PORTABLE, 900, "Maquette — Référentiels du tenant (portable 1280 px)",
              "Catalogues de valeurs du tenant (types de repas, causes de pertes…), valeurs bilingues et périodes de validité.")
    c = coque_portable(t, "admin", "Référentiels", ["Accueil", "Administration", "Référentiels"], "Référentiels",
                       "Listes de valeurs de votre organisation ; aucune n'est fixée par le logiciel", site=None,
                       actions=[("Nouveau catalogue", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    gauche = 300
    tableau(t, x, y, [("Catalogue", 220, "g"), ("Valeurs", 80, "d")], [
        [("l", "Types de repas"), "4"], [("l", "Types de plats"), "6"], [("l", "Familles d'aliments"), "14"],
        [("l", "Accords plat-féculent"), "22"], [("g", "Causes de pertes"), ("g", "9")], [("l", "Catégories de pertes"), "6"],
        [("l", "Allergènes"), "12"], [("l", "Types de traiteur"), "7"], [("l", "Unités et conversions"), "31"]], hl=48)
    t.rect(x, y + 40 + 4 * 48, 4, 48, "plein-p")
    dx, dl = x + gauche + 16, l - gauche - 16
    yc = carte(t, dx, y, dl, 520, "Causes de pertes", "Catalogue désigné pour le registre des pertes")
    boutons_droite(t, dx + dl - 16, y + 14, [("Ajouter une valeur", "p")])
    tableau(t, dx + 16, yc + 4, [("Code", 80, "g"), ("Libellé fr-CA", 155, "g"), ("Libellé en-CA", 145, "g"),
                                 ("En vigueur", 140, "g"), ("", 124, "g")], [
        ["PREV", "Erreur de prévision", "Forecast error", "Depuis 01-05", ("btn", "Modifier")],
        ["SURP", "Surproduction", "Overproduction", "Depuis 01-05", ("btn", "Modifier")],
        ["ROTA", "Rotation", "Stock rotation", "Depuis 01-05", ("btn", "Modifier")],
        ["PERE", "Péremption", "Expiry", "Depuis 01-05", ("btn", "Modifier")],
        ["REFU", "Refus", "Refusal", "Depuis 01-05", ("btn", "Modifier")],
        ["QUAL", "Qualité", "Quality", "Jusqu'au 11-30", ("btn", "Modifier")]], hl=56)
    annot(t, dx + dl - 220, y + 36, 1)
    return t


def parametres():
    t = Toile("23-parametres-portable", PORTABLE, 960, "Maquette — Paramètres de l'organisation (portable 1280 px)",
              "Seuils d'alertes, durée de vie hors ligne de la tablette, stratégie de prévision, fréquence des prises d'inventaire.")
    c = coque_portable(t, "admin", "Paramètres", ["Accueil", "Administration", "Paramètres"], "Paramètres de l'organisation",
                       "Chaque modification est versionnée et inscrite au journal de configuration", site=None)
    x, y, l = c["x"], c["y"], c["l"]
    demi = (l - 16) / 2
    yc = carte(t, x, y, demi, 420, "Seuils d'alertes")
    for etiquette, valeur, aide in [
            ("Date limite : alerter avant", "2 jours", None), ("Inventaire critique sous", "20 % du stock cible", None),
            ("Écart d'inventaire significatif", "10 %", "Au-delà, la prise demande une confirmation"),
            ("Écart de prix facturé", "1 % ou 5 $", None)]:
        yc += champ(t, x + 16, yc, demi - 32, etiquette, valeur, aide=aide) + 16
    yc = carte(t, x + demi + 16, y, demi, 420, "Tablette hors ligne")
    champ(t, x + demi + 32, yc, demi - 32, "Durée de vie des données hors ligne", "48 heures", "liste",
          aide="Passé ce délai, la tablette exige une reconnexion")
    case(t, x + demi + 32, yc + 100, "Effacer les données locales à la déconnexion", True)
    case(t, x + demi + 32, yc + 148, "Comptage à l'aveugle des prises d'inventaire", True)
    champ(t, x + demi + 32, yc + 210, demi - 32, "Fréquence des prises d'inventaire", "Hebdomadaire", "liste")
    y += 436
    yc = carte(t, x, y, l, 220, "Prévision et recommandations", "Stratégies offertes par le logiciel ; chaque calcul publie ses facteurs")
    champ(t, x + 16, yc, 380, "Stratégie de prévision des présences", "Moyenne pondérée corrigée du biais", "liste")
    champ(t, x + 412, yc, 200, "Historique pris en compte", "8 semaines", "liste")
    champ(t, x + 628, yc, 200, "Poids de la météo", "Moyen", "liste")
    boutons(t, x + 16, yc + 92, [("Enregistrer les paramètres", "p"), ("Annuler", "s")])
    annot(t, x + l - 20, y + 22, 1)
    return t


def reprise():
    t = Toile("23-connecteurs-reprise-portable", PORTABLE, 900, "Maquette — Connecteurs et reprise des données (portable)",
              "État des connecteurs ; lots de reprise des données (recettes, denrées, prix, inventaires) avec validation, "
              "rapport d'erreurs et rejeu.")
    c = coque_portable(t, "admin", "Connecteurs et reprise", ["Accueil", "Administration", "Connecteurs et reprise"],
                       "Connecteurs et reprise des données", "Les échanges passent par des connecteurs ; une reprise se valide avant d'être appliquée",
                       site=None)
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["Connecteurs", "Reprise des données"], 1)
    yc = carte(t, x, y, l, 150, "Nouveau lot de reprise", "Gabarits téléchargeables pour chaque type de données")
    champ(t, x + 16, yc, 260, "Type de données", "Recettes", "liste", requis=True)
    champ(t, x + 292, yc, 300, "Fichier", "recettes-hiver.xlsx", requis=True)
    boutons(t, x + 608, yc + 22, [("Valider le lot", "p"), ("Gabarit", "s")])
    y += 166
    y = tableau(t, x, y, [("Lot", 110, "g"), ("Type", 140, "g"), ("Déposé le", 140, "g"), ("Lignes", 100, "d"),
                          ("Rejetées", 100, "d"), ("État", 180, "g"), ("Actions", 222, "g")], [
        ["L-0012", "Recettes", "2026-12-03", "412", "7", ("b", "attention", "Validé avec erreurs"),
         ("btns", [("Rapport", "s"), ("Appliquer", "p")])],
        ["L-0011", "Denrées", "2026-12-01", "1 860", "0", ("b", "succes", "Appliqué"), ("btns", [("Rapport", "s")])],
        ["L-0010", "Prix", "2026-11-28", "1 236", "41", ("b", "erreur", "Rejeté"), ("btns", [("Rapport", "s"), ("Rejouer", "s")])]],
        hl=60, legende="Lots de reprise")
    y += 16
    alerte(t, x, y, l, 64, "Lot L-0012 : 7 lignes rejetées",
           "Ex. ligne 88 : unité « lb » inconnue pour « Beurre non salé » ; corriger le fichier puis rejouer le lot.", "attention")
    annot(t, x + l - 14, c["y"] + 70, 1)
    return t


# ── 24 Journaux et anomalies ─────────────────────────────────────────────────────────────────────────────────────────


def journaux():
    t = Toile("24-journaux-anomalies-portable", PORTABLE, 880, "Maquette — Journaux et anomalies (portable 1280 px)",
              "Anomalies détectées (corrections répétées, écarts hors norme, saisies incohérentes) et journaux d'audit et de "
              "configuration, filtrables et paginés.")
    c = coque_portable(t, "admin", "Journaux et anomalies", ["Accueil", "Administration", "Journaux et anomalies"],
                       "Journaux et anomalies", "Ce qui pourrait fausser les analyses ou les recommandations", site=None,
                       actions=[("Exporter", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["Anomalies (4)", "Journal d'audit", "Journal de configuration"], 0)
    champ(t, x, y, 220, "Type", "Tous", "liste")
    champ(t, x + 236, y, 220, "Site", "Tous", "liste")
    champ(t, x + 472, y, 200, "Depuis", "2026-11-26", "date")
    y += 84
    y = tableau(t, x, y, [("Détectée", 110, "g"), ("Type", 190, "g"), ("Objet", 300, "g"), ("Site", 140, "g"),
                          ("État", 120, "g"), ("", 132, "g")], [
        ["3 déc. 08:02", ("b", "erreur", "Corrections répétées"), "Prise CF-1 : cheddar corrigé 4 fois", "Camp Lac-Vert",
         ("b", "attention", "À examiner"), ("btn", "Examiner")],
        ["2 déc. 19:40", ("b", "attention", "Écart hors norme"), "Pertes du souper : 18 % produit",
         "Pointe-Boréale", ("b", "attention", "À examiner"), ("btn", "Examiner")],
        ["2 déc. 11:15", ("b", "attention", "Saisie incohérente"), "Présences 410 > capacité 240", "Pointe-Boréale",
         ("b", "succes", "Corrigée"), ("btn", "Consulter")],
        ["1 déc. 07:05", ("b", "info", "Exclue des calculs"), "Prévision du 30 nov. (panne)", "Camp Lac-Vert",
         ("b", "neutre", "Justifiée"), ("btn", "Consulter")]], hl=60)
    pagination(t, x, y + 16, "Page 1 de 1")
    annot(t, x + 310, c["y"] + 116, 1)
    return t


ECRANS = [prix_factures, budgets, transferts, menu_du_jour, traiteur_demande, traiteur_mes_demandes, traiteur_examen,
          rapports, fournisseur, referentiels, parametres, reprise, journaux]
