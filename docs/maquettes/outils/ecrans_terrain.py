"""Écrans du terrain : journée du site, commandes, réceptions, inventaire, registres, synchronisation (fiches 02 et 12 à 16)."""
from composants import (CIBLE, CIBLE_TABLETTE, Toile, alerte, annot, badge, bouton, boutons, boutons_droite, carte, case,
                        champ, coque_portable, coque_tablette, indicateur, lien, onglets, pagination, radio, tableau)

PORTABLE, TABLETTE, HAUTEUR_TABLETTE = 1280, 768, 1024
T = CIBLE_TABLETTE


# ── 02 Ma journée (tablette) ─────────────────────────────────────────────────────────────────────────────────────────


def journee():
    t = Toile("02-journee-du-site-tablette", TABLETTE, 1180, "Maquette — Ma journée, chef cuisinier (tablette 768 px)",
              "Présences prévues du repas avec leurs facteurs, production recommandée et ajustée par mets, denrées à utiliser "
              "en priorité, commandes de fin de service ; état hors ligne.")
    c = coque_tablette(t, "Ma journée — jeudi 3 décembre", ["Site au quotidien", "Ma journée"], "hors_ligne",
                       "3 saisies en attente · données du site au 3 déc. à 06:42")
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["Déjeuner", "Dîner", "Souper", "Collation de nuit"], 1, 16)
    yc = carte(t, x, y, l, 124, "Présences prévues au dîner : 148", "Intervalle 140 à 156 · réel du déjeuner : 141")
    t.texte(x + 16, yc + 20, "Contingents 152 · biais −3 % · neige forte −1 · forage +3", "", 15)
    lien(t, x + l - 16, yc + 0, "Pourquoi ce chiffre ?", 15, "end")
    annot(t, x + l - 14, y + 18, 1)
    y += 124 + 16
    y = tableau(t, x, y, [("Mets", 250, "g"), ("Recommandé", 140, "d"), ("À produire", 170, "d"), ("État", 160, "g")], [
        [("2", "Pâté chinois", "Recette v3 · louche n° 8"), "62 portions", ("champ", "60"), ("b", "info", "Ajusté")],
        [("2", "Saumon, sauce à l'aneth", "Recette v2"), "48 portions", ("champ", "48"), ("b", "neutre", "Prévu")],
        [("2", "Chili végé", "Recette v1"), "38 portions", ("champ", "30"), ("b", "info", "Ajusté")],
        [("2", "Potage aux carottes", "Recette v2"), "9 L", ("champ", "9"), ("b", "succes", "Produit")]],
        hl=64, legende="Production du dîner", taille=15)
    annot(t, x + 380, y - 4 * 64 - 54, 2)
    y += 16
    yc = carte(t, x, y, l, 150, "À utiliser en priorité", "Alertes du site")
    badge(t, x + 16, yc + 4, "Date limite", "attention")
    t.texte(x + 130, yc + 21, "Saumon frais — 4 kg — à utiliser d'ici le 4 déc.", "", 15)
    badge(t, x + 16, yc + 44, "Surplus", "info")
    t.texte(x + 130, yc + 61, "Riz pilaf d'hier — 3 kg — réemploi proposé au souper", "", 15)
    y += 166
    bouton(t, x, y, "Enregistrer la production du dîner", "p", h=T, l=l)
    y += T + 12
    largeur = (l - 12) / 2
    bouton(t, x, y, "Enregistrer un surplus", "s", h=T, l=largeur)
    bouton(t, x + largeur + 12, y, "Enregistrer une perte", "s", h=T, l=largeur)
    y += T + 12
    bouton(t, x, y, "Saisir les présences réelles", "s", h=T, l=largeur)
    bouton(t, x + largeur + 12, y, "Ouvrir la recette", "s", h=T, l=largeur)
    annot(t, x - 12, y - T - 12 + T / 2, 3)
    return t


# ── 12 Commandes ─────────────────────────────────────────────────────────────────────────────────────────────────────


def commande_portable():
    t = Toile("12-commande-preparation-portable", PORTABLE, 960, "Maquette — Préparation d'une commande (portable 1280 px)",
              "Besoins calculés par denrée (menus × présences − inventaire − commandes en attente), quantité arrondie à "
              "l'unité de commande, validation et envoi du bon.")
    c = coque_portable(t, "conseiller", "Commandes", ["Accueil", "Approvisionnement", "Commandes", "C-2026-0142"],
                       "Commande C-2026-0142", "Distribution Alimentaire Boréal · Camp Lac-Vert · livraison le 2026-12-08",
                       actions=[("Valider et envoyer", "p"), ("Retourner au chef", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    badge(t, x + 330, 104, "À valider", "attention")
    w = (l - 3 * 16) / 4
    indicateur(t, x, y, w, 104, "Montant estimé", "4 812,40 $")
    indicateur(t, x + w + 16, y, w, 104, "Lignes", "38")
    indicateur(t, x + 2 * (w + 16), y, w, 104, "Couvre les menus", "jours 6 à 19")
    indicateur(t, x + 3 * (w + 16), y, w, 104, "Préparée par", "M. Tremblay")
    y += 120
    t.texte(x, y + 18, "Besoin = menus prévus × présences prévues − inventaire − commandes en attente", "s", 14)
    y += 32
    y = tableau(t, x, y, [("Denrée", 200, "g"), ("Besoin (menus)", 130, "d"), ("Inventaire", 100, "d"),
                          ("En attente", 100, "d"), ("À commander", 120, "d"), ("Commandé", 190, "d"),
                          ("Prix convenu", 152, "d")], [
        ["Bœuf haché mi-maigre", "68,0 kg", "12,5 kg", "0", ("g", "55,5 kg"), ("champ", "6 caisses (60 kg)"), "11,32 $ / kg"],
        ["Pommes de terre", "140 kg", "35 kg", "0", ("g", "105 kg"), ("champ", "5 sacs (113 kg)"), "1,20 $ / kg"],
        ["Saumon frais", "24 kg", "4 kg", "0", ("g", "20 kg"), ("champ", "20 kg"), "19,80 $ / kg"],
        ["Farine tout usage", "30 kg", "3 kg", "20 kg", ("g", "7 kg"), ("champ", "1 sac (20 kg)"), "1,18 $ / kg"],
        ["Lait 2 %", "96 L", "22 L", "0", ("g", "74 L"), ("champ", "19 × 4 L"), "1,90 $ / L"]], hl=56,
        legende="Lignes de la commande (5 sur 38)")
    pagination(t, x, y + 16, "Page 1 de 8")
    annot(t, x + 900, c["y"] + 150, 1)
    y += CIBLE + 32
    alerte(t, x, y, l, 64, "Le bon sera envoyé par le canal du fournisseur : portail et courriel",
           "Une fois validé, le bon de commande ne se modifie plus ; un changement crée un avenant tracé.", "info")
    return t


def commande_tablette():
    t = Toile("12-commande-saisie-tablette", TABLETTE, HAUTEUR_TABLETTE, "Maquette — Saisie d'une commande (tablette 768 px)",
              "Le chef ajuste les quantités proposées hors ligne, avec des boutons moins et plus de 56 px ; la commande est "
              "mise en file et soumise au retour du réseau.")
    c = coque_tablette(t, "Commande — Distribution Boréal", ["Approvisionnement", "Commandes", "Nouvelle"], "hors_ligne",
                       "La commande sera soumise au retour du réseau", "Livraison demandée le 8 décembre · 38 lignes proposées")
    x, y, l = c["x"], c["y"], c["l"]
    champ(t, x, y, l, "Rechercher une denrée", "", h=T)
    y += 22 + T + 20
    lignes = [("Bœuf haché mi-maigre", "Proposé : 6 caisses de 10 kg", "6"), ("Pommes de terre", "Proposé : 5 sacs de 22,7 kg", "5"),
              ("Saumon frais", "Proposé : 20 kg", "20"), ("Farine tout usage", "Proposé : 1 sac de 20 kg", "2"),
              ("Lait 2 %", "Proposé : 19 contenants de 4 L", "19")]
    for nom, proposition, valeur in lignes:
        t.rect(x, y, l, 92, "carte", 8)
        t.texte(x + 16, y + 36, nom, "", 17, True)
        t.texte(x + 16, y + 62, proposition, "s", 14)
        bouton(t, x + l - 16 - 3 * T - 2 * 12 - 40, y + 18, "−", "s", h=T, l=T, taille=22)
        t.rect(x + l - 16 - 2 * T - 12 - 40, y + 18, T + 40, T, "champ", 6)
        t.texte(x + l - 16 - T - 12 - 8, y + 18 + 35, valeur, "", 20, True, "end")
        bouton(t, x + l - 16 - T, y + 18, "+", "s", h=T, l=T, taille=22)
        y += 104
    annot(t, x + l - 14, c["y"] + 6, 1)
    y += 8
    bouton(t, x, y, "Soumettre la commande au conseiller", "p", h=T, l=l)
    t.texte(x, y + T + 28, "Une quantité modifiée garde la proposition initiale à côté, pour la validation.", "s", 14)
    return t


# ── 13 Réception (tablette) ──────────────────────────────────────────────────────────────────────────────────────────


def reception():
    t = Toile("13-reception-tablette", TABLETTE, 1270, "Maquette — Réception d'une commande (tablette 768 px)",
              "Étapes de la réception, vérification article par article (quantité livrée, qualité, péremption, lieu), "
              "substitution, retour avec motif ; hors ligne.")
    c = coque_tablette(t, "Réception — C-2026-0142", ["Approvisionnement", "Réceptions", "C-2026-0142"], "hors_ligne",
                       "5 saisies en attente · la réception reste modifiable jusqu'à l'attestation",
                       "Distribution Alimentaire Boréal · bon de livraison BL-88412")
    x, y, l = c["x"], c["y"], c["l"]
    etapes = [("1. Bon de livraison", "succes", "Fait"), ("2. Articles", "info", "En cours"), ("3. Retours", "neutre", "À faire"),
              ("4. Attestation", "neutre", "À faire")]
    largeur = (l - 3 * 8) / 4
    for i, (etape, genre, etat) in enumerate(etapes):
        cx = x + i * (largeur + 8)
        t.rect(cx, y, largeur, 64, "carte", 8)
        t.texte(cx + 12, y + 26, etape, "", 15, True, max_l=largeur - 24)
        badge(t, cx + 12, y + 34, etat, genre)
    annot(t, x + l - 14, y - 4, 1)
    y += 80
    t.texte(x, y + 18, "Article 3 sur 12", "", 15, True)
    y += 32
    yc = carte(t, x, y, l, 330, "Saumon frais, filets", "Commandé : 20 kg · prix convenu 19,80 $ / kg")
    champ(t, x + 16, yc, 200, "Quantité livrée (kg)", "20", h=T)
    champ(t, x + 232, yc, 220, "Date de péremption", "2026-12-11", "date", h=T)
    champ(t, x + 468, yc, l - 484, "Lieu de stockage", "Chambre froide CF-1", "liste", h=T)
    t.texte(x + 16, yc + 112, "Qualité", "", 15, True)
    radio(t, x + 16, yc + 122, "Conforme", False, 16)
    radio(t, x + 170, yc + 122, "Non conforme", True, 16)
    champ(t, x + 16, yc + 172, 330, "Motif", "Qualité — chaîne du froid rompue", "liste", h=T, requis=True)
    champ(t, x + 362, yc + 172, l - 378, "Quantité retournée (kg)", "6", h=T, requis=True)
    annot(t, x + l - 14, y + 18, 2)
    y += 346
    yc = carte(t, x, y, l, 160, "Substitution : crème 35 % → crème 15 %", "Article 4 · le fournisseur a livré un autre produit")
    radio(t, x + 16, yc, "Accepter la substitution", False, 16)
    radio(t, x + 300, yc, "Refuser et retourner", True, 16)
    t.texte(x + 16, yc + 72, "Une substitution refusée devient un retour avec demande de remboursement.", "s", 14)
    y += 176
    boutons(t, x, y, [("Article précédent", "s"), ("Article suivant", "p")], h=T)
    y += T + 12
    bouton(t, x, y, "Enregistrer et terminer plus tard", "s", h=T, l=l)
    return t


# ── 14 Inventaire et prises d'inventaire ─────────────────────────────────────────────────────────────────────────────


def inventaire():
    t = Toile("14-inventaire-portable", PORTABLE, 900, "Maquette — Inventaire d'un site (portable 1280 px)",
              "Valeur de l'inventaire, théorique contre dernière prise, écart constaté, denrées à surveiller ; journal et bilan.")
    c = coque_portable(t, "conseiller", "Inventaire", ["Accueil", "Site au quotidien", "Inventaire"],
                       "Inventaire — Camp Lac-Vert", "Théorique : dernière prise + entrées − sorties (journal des mouvements en ajout seul)",
                       actions=[("Paramètres de l'inventaire", "s")])
    x, y, l = c["x"], c["y"], c["l"]
    w = (l - 3 * 16) / 4
    indicateur(t, x, y, w, 110, "Valeur de l'inventaire", "48 215 $", "42 denrées")
    indicateur(t, x + w + 16, y, w, 110, "Écart constaté", "−2,36 $", "Prise du 30 novembre")
    indicateur(t, x + 2 * (w + 16), y, w, 110, "Denrées à surveiller", "2", "1 stock négatif, 1 écart > 10 %", "erreur")
    indicateur(t, x + 3 * (w + 16), y, w, 110, "Prise en cours", "Aucune", "Prises d'inventaire de ce site")
    y += 126
    y += onglets(t, x, y, l, ["Par denrée", "Mouvements", "Bilan"], 0)
    y = tableau(t, x, y, [("Denrée", 250, "g"), ("Théorique", 120, "d"), ("Dernière prise", 190, "d"), ("Écart", 150, "d"),
                          ("Valeur", 110, "d"), ("Alerte", 172, "g")], [
        ["Farine tout usage", "3 kg", "5 kg le 30 nov.", "−2 kg (−40 %)", "3,54 $", ("b", "info", "Écart à expliquer")],
        ["Saumon frais", "−1 kg", "Jamais comptée", "—", "−19,80 $", ("b", "erreur", "Stock négatif")],
        ["Bœuf haché mi-maigre", "12,5 kg", "13 kg le 30 nov.", "−0,5 kg (−3,8 %)", "141,50 $", "Aucune"],
        ["Beurre non salé", "10 kg", "10 kg le 30 nov.", "0 kg (0 %)", "95,00 $", "Aucune"],
        ["Riz étuvé", "42 kg", "45 kg le 30 nov.", "−3 kg (−6,7 %)", "88,20 $", "Aucune"]], hl=52)
    pagination(t, x, y + 16, "Page 1 de 3")
    boutons_droite(t, x + l, y + 16, [("Ajuster avec un motif", "s")])
    annot(t, x + 630, y - 5 * 52 - 20, 1)
    return t


def prise_inventaire():
    t = Toile("14-prise-inventaire-tablette", TABLETTE, HAUTEUR_TABLETTE, "Maquette — Prise d'inventaire (tablette 768 px)",
              "Comptage article par article avec boutons de 56 px, progression, contrôle de cohérence d'un écart ; en ligne.")
    c = coque_tablette(t, "Prise d'inventaire — hebdomadaire", ["Site au quotidien", "Prises d'inventaire"], "en_ligne",
                       "Tout est synchronisé · 08:14", "Camp Lac-Vert · 18 articles comptés sur 42. 1 écart reste à confirmer.")
    x, y, l = c["x"], c["y"], c["l"]
    articles = [("Beurre non salé", "Unité de compte : bloc de 454 g", "22", None),
                ("Crème 35 %", "Unité de compte : contenant de 2 L", "6", None),
                ("Fromage cheddar", "Unité de compte : kg", "1", "écart de −85 % au théorique (6,8 kg) : recompter ou confirmer."),
                ("Lait 2 %", "Unité de compte : contenant de 4 L", "", None)]
    for nom, unite, valeur, ecart in articles:
        h = 140 + T + 12 if ecart else 92
        t.rect(x, y, l, h, "carte", 8)
        t.texte(x + 16, y + 36, nom, "", 17, True)
        t.texte(x + 16, y + 62, unite, "s", 14)
        bouton(t, x + l - 16 - 3 * T - 2 * 12 - 40, y + 18, "−", "s", h=T, l=T, taille=22)
        t.rect(x + l - 16 - 2 * T - 12 - 40, y + 18, T + 40, T, "champ-er" if ecart else "champ", 6)
        t.texte(x + l - 16 - T - 12 - 8, y + 18 + 35, valeur or "", "", 20, True, "end")
        bouton(t, x + l - 16 - T, y + 18, "+", "s", h=T, l=T, taille=22)
        if ecart:
            t.texte(x + 16, y + 112, "Attention : " + ecart, "er", 14, True, max_l=l - 48)
            annot(t, x + l - 18, y + 107, 1)
            boutons(t, x + 16, y + 132, [("Enregistrer le compte", "s"), ("Confirmer le compte", "p")], h=T)
        y += h + 12
    y += 4
    largeur = (l - 12) / 2
    bouton(t, x, y, "Suspendre la prise", "s", h=T, l=largeur)
    bouton(t, x + largeur + 12, y, "Terminer la prise", "p", h=T, l=largeur)
    t.texte(x, y + T + 28, "Comptage à l'aveugle : le théorique n'apparaît qu'en cas d'écart de plus de 10 %.", "s", 14)
    return t


# ── 15 Registres : pertes, surplus, congélation (tablette) ──────────────────────────────────────────────────────────


def _registre(nom, actif, titre, description, champs, liste_titre, liste, bouton_libelle, detail):
    t = Toile(nom, TABLETTE, HAUTEUR_TABLETTE, titre, description)
    c = coque_tablette(t, "Registres du site", ["Site au quotidien", "Registres"], "hors_ligne", detail)
    x, y, l = c["x"], c["y"], c["l"]
    y += onglets(t, x, y, l, ["Congélation", "Surplus", "Pertes"], actif, 16)
    demi = (l - 16) / 2
    for i, (etiquette, valeur, genre, requis) in enumerate(champs):
        cx = x if i % 2 == 0 else x + demi + 16
        champ(t, cx, y, demi, etiquette, valeur, genre, h=T, requis=requis)
        if i % 2 == 1:
            y += 22 + T + 16
    if len(champs) % 2:
        y += 22 + T + 16
    bouton(t, x, y, bouton_libelle, "p", h=T, l=l)
    annot(t, x - 12, y + T / 2, 1)
    y += T + 24
    y = tableau(t, x, y, [(a, b, c_) for a, b, c_ in liste[0]], liste[1], hl=60, legende=liste_titre, taille=15)
    return t


def registre_pertes():
    return _registre(
        "15-registre-pertes-tablette", 2, "Maquette — Registre des pertes (tablette 768 px)",
        "Saisie d'une perte : denrée ou mets, quantité, catégorie et cause issues des référentiels, lieu ; pertes du jour.",
        [("Denrée ou mets", "Pâté chinois", "liste", True), ("Quantité", "4,5 kg", "texte", True),
         ("Catégorie de perte", "Production", "liste", True), ("Cause", "Surproduction", "liste", True),
         ("Lieu", "Cuisine", "liste", False), ("Commentaire", "Bac de service non servi", "texte", False)],
        "Pertes du jour",
        ([("Heure", 90, "g"), ("Denrée ou mets", 230, "g"), ("Quantité", 110, "d"), ("Cause", 140, "g"), ("État", 150, "g")],
         [["13:42", "Pâté chinois", "4,5 kg", "Surproduction", ("b", "attention", "En attente")],
          ["12:58", "Retours de cabarets", "2,1 kg", "Refus", ("b", "attention", "En attente")],
          ["07:15", "Lait 2 %", "4 L", "Péremption", ("b", "succes", "Synchronisée")]]),
        "Enregistrer la perte", "2 saisies en attente de synchronisation")


def registre_surplus():
    return _registre(
        "15-registre-surplus-tablette", 1, "Maquette — Registre des surplus et du réemploi (tablette 768 px)",
        "Saisie d'un surplus : mets, quantité, conservation, lieu, date limite ; réemploi proposé dans les menus suivants.",
        [("Mets", "Riz pilaf", "liste", True), ("Quantité", "3 kg", "texte", True),
         ("Conservation", "Réfrigéré (4 °C)", "liste", True), ("Utiliser au plus tard", "2026-12-05", "date", True),
         ("Lieu de stockage", "Chambre froide CF-1", "liste", True)],
        "Surplus disponibles",
        ([("Mets", 200, "g"), ("Quantité", 100, "d"), ("Limite", 110, "g"), ("Réemploi proposé", 310, "g")],
         [["Riz pilaf", "3 kg", "5 déc.", ("2", "Souper jour 2 : riz frit", "Accepté par le conseiller")],
          ["Purée de pommes", "5 kg", "4 déc.", ("2", "Dîner du 4 : pâté chinois", "Proposé")],
          ["Poulet rôti", "2,4 kg", "4 déc.", ("2", "Aucun réemploi trouvé", "Congeler avant le 4 déc.")]]),
        "Enregistrer le surplus", "1 saisie en attente de synchronisation")


def registre_congelation():
    return _registre(
        "15-registre-congelation-tablette", 0, "Maquette — Registre de congélation (tablette 768 px)",
        "Saisie d'une congélation : produit, lot, quantité, date, durée de conservation, emplacement ; date limite calculée.",
        [("Produit", "Poulet rôti (surplus)", "liste", True), ("Quantité", "2,4 kg", "texte", True),
         ("Congelé le", "2026-12-03", "date", True), ("Durée de conservation", "3 mois (référentiel)", "liste", True),
         ("Emplacement", "Congélateur C-2, tablette 3", "liste", True), ("Utiliser au plus tard", "2027-03-03", "indice", False)],
        "Au congélateur",
        ([("Produit", 220, "g"), ("Quantité", 100, "d"), ("Emplacement", 170, "g"), ("Utiliser avant", 230, "g")],
         [["Poulet rôti (surplus)", "2,4 kg", "C-2, tablette 3", ("2", "2027-03-03", "Calculée")],
          ["Sauce à spaghetti", "12 L", "C-2, tablette 1", ("2", "2026-12-09", "Utiliser en priorité")],
          ["Bœuf haché, lot 4471", "20 kg", "C-1", ("2", "2027-02-15", "Lot du fournisseur")]]),
        "Enregistrer la congélation", "1 saisie en attente de synchronisation")


# ── 16 Synchronisation et conflits (tablette) ────────────────────────────────────────────────────────────────────────


def synchronisation():
    t = Toile("16-synchronisation-tablette", TABLETTE, 1080,
              "Maquette — File de synchronisation et conflit (tablette 768 px)",
              "File des saisies locales et résultat de chacune (appliquée, doublon, conflit, en attente) ; un conflit montre "
              "les deux valeurs et laisse choisir ; validité des données téléchargées.")
    c = coque_tablette(t, "Synchronisation", ["Site au quotidien", "Synchronisation"], "conflit",
                       "4 appliquées · 1 doublon ignoré · 1 conflit à résoudre")
    x, y, l = c["x"], c["y"], c["l"]
    yc = carte(t, x, y, l, 240, "Conflit : prise d'inventaire, beurre non salé", "Chambre froide CF-1 · saisi à 07:52")
    t.texte(x + 16, yc + 12, "Votre valeur : 22 blocs (hors ligne, 07:52)", "", 16, True)
    t.texte(x + 16, yc + 40, "Valeur du serveur : 20 blocs (J. Gagnon, 07:55)", "", 16)
    t.texte(x + 16, yc + 66, "Rien n'est écrasé sans votre choix.", "s", 14)
    largeur = (l - 32 - 12) / 2
    bouton(t, x + 16, yc + 86, "Garder ma valeur", "p", h=T, l=largeur)
    bouton(t, x + 16 + largeur + 12, yc + 86, "Garder celle du serveur", "s", h=T, l=largeur)
    annot(t, x + l - 14, y + 18, 1)
    y += 256
    y = tableau(t, x, y, [("Heure", 90, "g"), ("Saisie", 250, "g"), ("Site", 160, "g"), ("Résultat", 220, "g")], [
        ["07:15", "Perte — lait 2 %", "Camp Lac-Vert", ("b", "succes", "Appliquée")],
        ["07:31", "Réception — C-2026-0141", "Camp Lac-Vert", ("b", "succes", "Appliquée")],
        ["07:31", "Réception — C-2026-0141", "Camp Lac-Vert", ("b", "neutre", "Doublon ignoré")],
        ["07:52", "Prise d'inventaire — beurre", "Camp Lac-Vert", ("b", "erreur", "Conflit")],
        ["08:02", "Surplus — riz pilaf", "Camp Lac-Vert", ("b", "succes", "Appliquée")],
        ["08:10", "Production — dîner", "Camp Lac-Vert", ("b", "succes", "Appliquée")]], hl=56,
        legende="Saisies de la session", taille=15)
    y += 20
    yc = carte(t, x, y, l, 156, "Données du site sur cette tablette", None)
    t.texte(x + 16, yc + 10, "Téléchargées le 3 déc. à 06:42 · valides jusqu'au 5 déc. à 06:42", "", 15)
    t.texte(x + 16, yc + 34, "Chiffrées sur l'appareil ; effacées à la déconnexion.", "s", 14)
    bouton(t, x + 16, yc + 50, "Télécharger à nouveau les données du site", "s", h=T)
    return t


ECRANS = [journee, commande_portable, commande_tablette, reception, inventaire, prise_inventaire, registre_congelation,
          registre_surplus, registre_pertes, synchronisation]
