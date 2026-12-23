"""Composants des fils de fer : toile SVG, contrôles, coques (portable, tablette, téléphone) et navigation par rôle.

Chaque composant reprend une règle du système de design (docs/maquettes/README.md §2) : cibles d'au moins 44 px (56 px sur la
tablette de cuisine), au moins 12 px entre deux commandes, état toujours écrit en texte (jamais la seule couleur), aucune
superposition hors des modales. La toile estime la largeur de chaque texte borné et signale tout débordement.
"""
from xml.sax.saxutils import escape

from palette import CLAIR

POLICE = 'system-ui, -apple-system, "Segoe UI", Roboto, Arial, sans-serif'
ECART = 12          # espace minimal entre deux commandes (≥ 8 px exigés)
CIBLE = 44          # cible minimale (WCAG 2.5.8, porté à 44 px par la norme du produit)
CIBLE_TABLETTE = 56  # tablette en cuisine : gants, mains mouillées


def n(v: float) -> str:
    return f"{round(v, 1):g}"


def largeur_texte(texte: str, taille: float, gras: bool = False) -> float:
    """Estimation prudente de la largeur d'un texte en police système."""
    total = 0.0
    for c in texte:
        if c in " .,;:'’|iljtf·()/-«»":
            total += 0.32
        elif c in "mwMW":
            total += 0.86
        elif c.isupper() or c in "%$€":
            total += 0.68
        elif c.isdigit():
            total += 0.57
        else:
            total += 0.54
    return total * taille * (1.06 if gras else 1.0) * 1.04


class Toile:
    """Une image SVG autonome : <title> et <desc> pour les technologies d'assistance, styles internes, aucune ressource distante."""

    def __init__(self, nom: str, largeur: int, hauteur: int, titre: str, description: str, theme: dict = CLAIR):
        self.nom, self.largeur, self.hauteur = nom, largeur, hauteur
        self.titre, self.description, self.theme = titre, description, theme
        self.parties: list[str] = []
        self.debordements: list[str] = []

    def ajouter(self, fragment: str) -> None:
        self.parties.append(fragment)

    def rect(self, x, y, l, h, classe, rx=0):
        if x < -0.5 or y < -0.5 or x + l > self.largeur + 0.5 or y + h > self.hauteur + 0.5:
            self.debordements.append(f"{self.nom} : rectangle {classe} ({x:.0f}, {y:.0f}, {l:.0f}×{h:.0f}) hors de la toile")
        self.ajouter(f'<rect x="{n(x)}" y="{n(y)}" width="{n(l)}" height="{n(h)}" rx="{n(rx)}" class="{classe}"/>')

    def ligne(self, x1, y1, x2, y2, classe="sep"):
        self.ajouter(f'<line x1="{n(x1)}" y1="{n(y1)}" x2="{n(x2)}" y2="{n(y2)}" class="{classe}"/>')

    def chemin(self, d, classe):
        self.ajouter(f'<path d="{d}" class="{classe}"/>')

    def cercle(self, cx, cy, r, classe):
        self.ajouter(f'<circle cx="{n(cx)}" cy="{n(cy)}" r="{n(r)}" class="{classe}"/>')

    def texte(self, x, y, contenu, classe="", taille=14, gras=False, ancre="start", max_l=None):
        if max_l is not None and largeur_texte(contenu, taille, gras) > max_l:
            self.debordements.append(f"{self.nom} : « {contenu} » dépasse {max_l:.0f} px")
        attributs = f' class="{classe}"' if classe else ""
        # Style en ligne : un attribut de présentation céderait devant la règle « text » de la feuille interne.
        declarations = (f"font-size:{n(taille)}px;" if taille != 14 else "") + ("font-weight:700;" if gras else "")
        style = f' style="{declarations}"' if declarations else ""
        poids = ""
        ancrage = f' text-anchor="{ancre}"' if ancre != "start" else ""
        self.ajouter(f'<text x="{n(x)}" y="{n(y)}"{attributs}{style}{poids}{ancrage}>{escape(contenu)}</text>')

    def svg(self) -> str:
        t = self.theme
        styles = (
            f"text{{font-family:{POLICE};font-size:14px;fill:{t['texte']}}}"
            f".s{{fill:{t['secondaire']}}}.ti{{fill:{t['titre']}}}.bl{{fill:{t['sur_entete']}}}"
            f".pr{{fill:{t['primaire']}}}.sp{{fill:{t['sur_primaire']}}}.er{{fill:{t['erreur']}}}"
            f".li{{fill:{t['primaire']};text-decoration:underline}}"
            f".page{{fill:{t['page']}}}.carte{{fill:{t['fond']};stroke:{t['carte']}}}.fond{{fill:{t['fond']}}}"
            f".surface{{fill:{t['surface']}}}.entete{{fill:{t['entete']}}}.actif{{fill:{t['actif']}}}"
            f".accent{{fill:{t['accent_entete']}}}.btn-p{{fill:{t['primaire']}}}"
            f".btn-s{{fill:{t['fond']};stroke:{t['primaire']};stroke-width:2}}"
            f".btn-d{{fill:{t['fond']};stroke:{t['erreur']};stroke-width:2}}"
            f".btn-e{{fill:none;stroke:{t['sur_entete']};stroke-width:2}}"
            f".btn-i{{fill:{t['fond']};stroke:{t['bordure']};stroke-width:1}}"
            f".champ{{fill:{t['fond']};stroke:{t['bordure']}}}.champ-er{{fill:{t['fond']};stroke:{t['erreur']};stroke-width:2}}"
            f".sep{{stroke:{t['bordure']};stroke-width:1}}.sep-l{{stroke:{t['carte']};stroke-width:1}}"
            f".trait{{fill:none;stroke:{t['texte']};stroke-width:2}}.trait-p{{fill:none;stroke:{t['primaire']};stroke-width:2}}"
            f".trait-bl{{fill:none;stroke:{t['sur_entete']};stroke-width:2}}"
            f".plein-p{{fill:{t['primaire']}}}.plein-t{{fill:{t['texte']}}}"
            f".focus{{fill:none;stroke:{t['primaire']};stroke-width:3}}"
            f".barre{{fill:{t['primaire']}}}.barre-v{{fill:{t['fond']};stroke:{t['primaire']};stroke-width:2}}"
            f".photo{{fill:{t['surface']};stroke:{t['bordure']};stroke-dasharray:6 4}}"
            f".voile{{fill:#000000;fill-opacity:0.5}}"
            f".annot{{fill:{t['annotation']}}}.sa{{fill:{t['sur_annotation']}}}"
        )
        for genre in ("succes", "attention", "erreur", "info", "neutre"):
            styles += (f".f-{genre}{{fill:{t['fond_' + genre]}}}.c-{genre}{{fill:{t[genre]}}}"
                       f".b-{genre}{{fill:none;stroke:{t[genre]};stroke-width:2}}")
        corps = "\n".join(self.parties)
        return (
            '<?xml version="1.0" encoding="UTF-8"?>\n'
            f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.largeur}" height="{self.hauteur}" '
            f'viewBox="0 0 {self.largeur} {self.hauteur}" role="img" aria-labelledby="titre desc" lang="fr-CA">\n'
            f'<title id="titre">{escape(self.titre)}</title>\n<desc id="desc">{escape(self.description)}</desc>\n'
            f"<style>{styles}</style>\n{corps}\n</svg>\n"
        )


# ── Contrôles ───────────────────────────────────────────────────────────────────────────────────────────────────────────


def bouton(t: Toile, x, y, libelle, genre="s", h=CIBLE, l=None, taille=15) -> float:
    """Bouton : p principal, s secondaire, d destructeur, e sur bandeau, i discret (bordure de champ). Rend sa largeur."""
    largeur = l or max(CIBLE, largeur_texte(libelle, taille, True) + 32)
    t.rect(x, y, largeur, h, {"p": "btn-p", "s": "btn-s", "d": "btn-d", "e": "btn-e", "i": "btn-i"}[genre], 6)
    classe = {"p": "sp", "s": "pr", "d": "er", "e": "bl", "i": ""}[genre]
    t.texte(x + largeur / 2, y + h / 2 + taille * 0.35, libelle, classe, taille, True, "middle", largeur - 12)
    return largeur


def boutons(t: Toile, x, y, liste, h=CIBLE, ecart=ECART, taille=15) -> float:
    """Rangée de boutons espacés d'au moins 12 px ; rend l'abscisse de fin."""
    for libelle, genre in liste:
        x += bouton(t, x, y, libelle, genre, h, taille=taille) + ecart
    return x - ecart


def boutons_droite(t: Toile, x_fin, y, liste, h=CIBLE, ecart=ECART, taille=15) -> float:
    """Rangée de boutons alignée à droite ; rend l'abscisse de début."""
    largeurs = [max(CIBLE, largeur_texte(lib, taille, True) + 32) for lib, _ in liste]
    x = x_fin - sum(largeurs) - ecart * (len(liste) - 1)
    boutons(t, x, y, liste, h, ecart, taille)
    return x


def lien(t: Toile, x, y, libelle, taille=14, ancre="start", max_l=None):
    """Lien souligné, centré verticalement dans une cible de 44 px dont `y` est le haut."""
    t.texte(x, y + CIBLE / 2 + taille * 0.35, libelle, "li", taille, False, ancre, max_l)


def chevron(t: Toile, x, y, classe="trait"):
    t.chemin(f"M{n(x - 5)} {n(y - 3)} L{n(x)} {n(y + 3)} L{n(x + 5)} {n(y - 3)}", classe)


def champ(t: Toile, x, y, l, etiquette, valeur="", genre="texte", aide=None, erreur=None, h=CIBLE, requis=False) -> float:
    """Champ libellé (étiquette au-dessus, jamais en surimpression). Rend la hauteur occupée."""
    t.texte(x, y + 14, etiquette + (" (obligatoire)" if requis else ""), "", 14, True, max_l=l)
    haut = y + 22
    t.rect(x, haut, l, h, "champ-er" if erreur else "champ", 6)
    classe = "s" if genre == "indice" else ""
    marge = 40 if genre in ("liste", "date") else 12
    if valeur:
        t.texte(x + 12, haut + h / 2 + 5, valeur, classe, 15, max_l=l - marge - 8)
    if genre == "liste":
        chevron(t, x + l - 20, haut + h / 2)
    if genre == "date":
        t.rect(x + l - 30, haut + h / 2 - 8, 18, 16, "trait", 2)
        t.ligne(x + l - 30, haut + h / 2 - 3, x + l - 12, haut + h / 2 - 3, "trait")
    bas = haut + h
    if erreur:
        t.texte(x, bas + 18, "Erreur : " + erreur, "er", 13, True, max_l=l)
        bas += 24
    elif aide:
        t.texte(x, bas + 18, aide, "s", 13, max_l=l)
        bas += 24
    return bas - y


def case(t: Toile, x, y, libelle, coche=False, taille=15, max_l=None):
    """Case à cocher de 24 px dans une cible de 44 px, libellé à droite."""
    t.rect(x, y + 10, 24, 24, "champ", 4)
    if coche:
        t.chemin(f"M{n(x + 5)} {n(y + 22)} L{n(x + 10)} {n(y + 28)} L{n(x + 19)} {n(y + 15)}", "trait-p")
    t.texte(x + 34, y + 22 + taille * 0.35, libelle, "", taille, max_l=max_l)


def radio(t: Toile, x, y, libelle, choisi=False, taille=15, max_l=None) -> float:
    t.cercle(x + 12, y + 22, 11, "champ")
    if choisi:
        t.cercle(x + 12, y + 22, 6, "plein-p")
    t.texte(x + 32, y + 22 + taille * 0.35, libelle, "", taille, max_l=max_l)
    return 32 + largeur_texte(libelle, taille) + 8


def badge(t: Toile, x, y, texte, genre="neutre", taille=12.5, ancre="start") -> float:
    """Pastille d'état : le texte dit l'état, la couleur le double (1.4.1)."""
    largeur = largeur_texte(texte, taille, True) + 18
    if ancre == "end":
        x -= largeur
    t.rect(x, y, largeur, 24, f"f-{genre}", 12)
    t.texte(x + largeur / 2, y + 16.5, texte, f"c-{genre}", taille, True, "middle")
    return largeur


def alerte(t: Toile, x, y, l, h, titre, texte="", genre="attention"):
    """Bandeau d'alerte : bordure gauche de 4 px, titre écrit (« Attention : … »)."""
    t.rect(x, y, l, h, f"f-{genre}", 6)
    t.rect(x, y, 5, h, f"c-{genre}", 0)
    t.texte(x + 18, y + 24, titre, f"c-{genre}", 15, True, max_l=l - 30)
    if texte:
        t.texte(x + 18, y + 46, texte, "", 14, max_l=l - 30)


def carte(t: Toile, x, y, l, h, titre=None, sous_titre=None) -> float:
    """Carte (section) : fond blanc, bordure décorative ; rend l'ordonnée du contenu."""
    t.rect(x, y, l, h, "carte", 10)
    if not titre:
        return y + 16
    t.texte(x + 16, y + 30, titre, "ti", 17, True, max_l=l - 32)
    if sous_titre:
        t.texte(x + 16, y + 52, sous_titre, "s", 13, max_l=l - 32)
        return y + 66
    return y + 46


def indicateur(t: Toile, x, y, l, h, libelle, valeur, note=None, genre_note=None):
    t.rect(x, y, l, h, "carte", 10)
    t.texte(x + 16, y + 28, libelle, "", 14, True, max_l=l - 32)
    t.texte(x + 16, y + 66, valeur, "ti", 30, True, max_l=l - 32)
    if note and genre_note:
        badge(t, x + 16, y + h - 36, note, genre_note)
    elif note:
        t.texte(x + 16, y + h - 18, note, "s", 13, max_l=l - 32)


def onglets(t: Toile, x, y, l, libelles, actif=0, taille=15) -> float:
    """Liste d'onglets (role=tablist) : l'onglet choisi est en gras, souligné de 3 px ; rend la hauteur."""
    t.ligne(x, y + CIBLE, x + l, y + CIBLE, "sep-l")
    cx = x
    for i, libelle in enumerate(libelles):
        largeur = largeur_texte(libelle, taille, True) + 28
        if i == actif:
            t.rect(cx, y + CIBLE - 3, largeur, 3, "plein-p")
        t.texte(cx + largeur / 2, y + 27, libelle, "pr" if i == actif else "", taille, i == actif, "middle")
        cx += largeur + 4
    if cx - x > l:
        t.debordements.append(f"{t.nom} : onglets {libelles} dépassent {l} px")
    return CIBLE + 12


def pagination(t: Toile, x, y, texte="Page 1 de 4"):
    xb = x + bouton(t, x, y, "Précédente", "s") + 16
    t.texte(xb, y + 27, texte, "", 14, True)
    bouton(t, xb + largeur_texte(texte, 14, True) + 16, y, "Suivante", "s")


def annot(t: Toile, x, y, numero):
    """Pastille d'annotation (violette) : renvoie à la fiche .md ; elle ne fait pas partie de l'interface."""
    t.cercle(x, y, 12, "annot")
    t.texte(x, y + 4.5, str(numero), "sa", 13, True, "middle")


def tableau(t: Toile, x, y, colonnes, lignes, hl=CIBLE + 4, legende=None, taille=14, entete=True) -> float:
    """Tableau natif : en-têtes sur la surface, séparateurs de la couleur de bordure, colonnes à largeur fixe.

    colonnes : [(titre, largeur, "g" | "d" | "c")] ; cellule : texte, ou ("b", genre, texte) pastille, ("l", texte) lien,
    ("btn", texte[, genre]) bouton, ("g", texte) gras, ("s", texte) secondaire, ("2", texte, sous-texte) deux lignes,
    ("btns", [(texte, genre), …]) boutons, ("champ", valeur) champ de saisie, ("case", coche) case à cocher.
    Rend l'ordonnée de fin.
    """
    largeur = sum(c[1] for c in colonnes)
    if legende:
        t.texte(x, y + 16, legende, "", 15, True, max_l=largeur)
        y += 28
    if entete:
        t.rect(x, y, largeur, 40, "surface")
        cx = x
        for titre, l, align in colonnes:
            tx, ancre = _ancrage(cx, l, align)
            t.texte(tx, y + 25, titre, "", 13.5, True, ancre, l - 16)
            cx += l
        y += 40
        t.ligne(x, y, x + largeur, y)
    for rangee in lignes:
        cx = x
        for (titre, l, align), cellule in zip(colonnes, rangee):
            _cellule(t, cx, y, l, hl, align, cellule, taille)
            cx += l
        y += hl
        t.ligne(x, y, x + largeur, y)
    return y


def _ancrage(cx, l, align):
    return {"g": (cx + 8, "start"), "d": (cx + l - 8, "end"), "c": (cx + l / 2, "middle")}[align]


def _cellule(t: Toile, cx, y, l, hl, align, cellule, taille):
    tx, ancre = _ancrage(cx, l, align)
    milieu = y + hl / 2 + taille * 0.35
    if isinstance(cellule, str):
        t.texte(tx, milieu, cellule, "", taille, False, ancre, l - 16)
        return
    sorte = cellule[0]
    if sorte == "g":
        t.texte(tx, milieu, cellule[1], "", taille, True, ancre, l - 16)
    elif sorte == "s":
        t.texte(tx, milieu, cellule[1], "s", taille - 1, False, ancre, l - 16)
    elif sorte == "l":
        t.texte(tx, milieu, cellule[1], "li", taille, False, ancre, l - 16)
    elif sorte == "2":
        t.texte(tx, y + hl / 2 - 3, cellule[1], "", taille, True, ancre, l - 16)
        t.texte(tx, y + hl / 2 + 15, cellule[2], "s", 12.5, False, ancre, l - 16)
    elif sorte == "b":
        largeur = largeur_texte(cellule[2], 12.5, True) + 18
        bx = {"g": cx + 8, "d": cx + l - 8 - largeur, "c": cx + (l - largeur) / 2}[align]
        badge(t, bx, y + hl / 2 - 12, cellule[2], cellule[1])
        _verifier_cellule(t, bx + largeur, cx + l, cellule[2])
    elif sorte == "btn":
        genre = cellule[2] if len(cellule) > 2 else "s"
        fin = cx + 8 + bouton(t, cx + 8, y + (hl - CIBLE) / 2, cellule[1], genre, taille=14)
        _verifier_cellule(t, fin, cx + l, cellule[1])
    elif sorte == "btns":
        fin = boutons(t, cx + 8, y + (hl - CIBLE) / 2, cellule[1], taille=14)
        _verifier_cellule(t, fin, cx + l, str(cellule[1]))
    elif sorte == "champ":
        t.rect(cx + 8, y + (hl - CIBLE) / 2, l - 16, CIBLE, "champ", 6)
        t.texte(cx + l - 18, milieu, cellule[1], "", taille + 1, True, "end", l - 32)
    elif sorte == "case":
        case(t, cx + (l - 24) / 2 - 0, y + (hl - CIBLE) / 2, "", cellule[1])


def _verifier_cellule(t: Toile, fin, bord, contenu):
    if fin > bord - 4:
        t.debordements.append(f"{t.nom} : « {contenu} » déborde de sa cellule de {fin - bord + 4:.0f} px")


def barres_horizontales(t: Toile, x, y, l, donnees, maximum, libelle_l=190, hl=34, unite=""):
    """Barres horizontales : libellé, piste, valeur écrite (la barre ne porte jamais seule l'information)."""
    piste = l - libelle_l - 90
    for i, (libelle, valeur, texte_valeur) in enumerate(donnees):
        yy = y + i * hl
        t.texte(x, yy + 18, libelle, "", 14, max_l=libelle_l - 8)
        t.rect(x + libelle_l, yy + 6, max(2, piste * valeur / maximum), 16, "barre", 2)
        t.texte(x + l, yy + 18, texte_valeur + unite, "", 14, True, "end")
    return y + len(donnees) * hl


def barres_comparees(t: Toile, x, y, l, h, etiquettes, series, maximum, legendes):
    """Barres verticales appariées : série 1 pleine, série 2 en contour (distinctes sans la couleur), valeurs écrites."""
    t.ligne(x, y + h, x + l, y + h)
    pas = l / len(etiquettes)
    largeur_barre = min(26, pas / 3)
    for i, etiquette in enumerate(etiquettes):
        cx = x + i * pas + pas / 2
        for j, serie in enumerate(series):
            valeur = serie[i]
            if valeur is None:
                continue
            hb = h * valeur / maximum
            bx = cx - largeur_barre - 2 + j * (largeur_barre + 4)
            t.rect(bx, y + h - hb, largeur_barre, hb, "barre" if j == 0 else "barre-v", 2)
            t.texte(bx + largeur_barre / 2, y + h - hb - 6, f"{valeur:g}", "", 11.5, False, "middle")
        t.texte(cx, y + h + 18, etiquette, "", 12.5, False, "middle", pas - 4)
    lx = x
    for j, legende in enumerate(legendes):
        t.rect(lx, y + h + 32, 16, 16, "barre" if j == 0 else "barre-v", 2)
        t.texte(lx + 22, y + h + 45, legende, "", 13)
        lx += largeur_texte(legende, 13) + 50


def modale(t: Toile, x, y, l, h, titre) -> tuple:
    """Modale <dialog> : voile sur toute la page (seule superposition admise), titre, bouton « Fermer »."""
    t.rect(0, 0, t.largeur, t.hauteur, "voile")
    t.rect(x, y, l, h, "carte", 8)
    t.texte(x + 24, y + 40, titre, "ti", 20, True, max_l=l - 150)
    bouton(t, x + l - 24 - 92, y + 14, "Fermer", "s", l=92)
    t.ligne(x, y + 70, x + l, y + 70, "sep-l")
    return x + 24, y + 90, l - 48


# ── Navigation par rôle (docs/maquettes/README.md §3) ─────────────────────────────────────────────────────────────────

GROUPES = {
    "ensemble": ("Vue d'ensemble", ["Tableau de bord", "Alertes"]),
    "planification": ("Planification", ["Bottin de recettes", "Coût de revient", "Cycles et menus", "Règles de composition",
                                        "Recommandations", "Contingents et présences", "Prévisions"]),
    "approvisionnement": ("Approvisionnement", ["Catalogue des denrées", "Prix et contrats", "Commandes", "Réceptions"]),
    "quotidien": ("Site au quotidien", ["Ma journée", "Inventaire", "Prises d'inventaire", "Registres",
                                        "Transferts intersites", "Demandes de traiteur", "Synchronisation"]),
    "finances": ("Finances", ["Prix facturés", "Budgets", "Rapports"]),
    "structure": ("Structure", ["Sites et lieux de stockage", "Organisations partenaires"]),
    "administration": ("Administration", ["Référentiels", "Paramètres", "Rôles et accès", "Connecteurs et reprise",
                                          "Journaux et anomalies"]),
    "fournisseur": ("Espace fournisseur", ["Mes commandes", "Mes articles", "Mes listes de prix", "Mes crédits et charges"]),
    "resident": ("Espace résident", ["Menu du jour", "Mes demandes de traiteur"]),
    "compte": ("Mon compte", ["Profil et langue"]),
}

# Liens retenus par rôle (matrice des opérations par rôle) : un rôle ne voit que les liens de ses permissions.
NAVIGATION = {
    "conseiller": [("ensemble", None), ("planification", None),
                   ("approvisionnement", None),
                   ("quotidien", ["Inventaire", "Registres", "Transferts intersites", "Demandes de traiteur"]),
                   ("finances", None), ("structure", None), ("compte", None)],
    "contrats": [("ensemble", ["Tableau de bord"]),
                 ("planification", ["Bottin de recettes", "Coût de revient", "Cycles et menus", "Règles de composition",
                                    "Contingents et présences", "Prévisions"]),
                 ("approvisionnement", None), ("quotidien", ["Inventaire", "Registres", "Transferts intersites"]),
                 ("finances", None), ("structure", None), ("compte", None)],
    "chef": [("quotidien", None), ("ensemble", None),
             ("planification", ["Bottin de recettes", "Coût de revient", "Cycles et menus", "Contingents et présences",
                                "Prévisions"]),
             ("approvisionnement", None), ("structure", ["Sites et lieux de stockage"]), ("compte", None)],
    "gerant": [("ensemble", ["Tableau de bord"]),
               ("planification", ["Bottin de recettes", "Coût de revient", "Cycles et menus", "Contingents et présences",
                                  "Prévisions"]),
               ("approvisionnement", ["Catalogue des denrées", "Commandes", "Réceptions"]),
               ("quotidien", ["Inventaire", "Registres", "Transferts intersites", "Demandes de traiteur"]),
               ("finances", ["Budgets", "Rapports"]), ("structure", ["Sites et lieux de stockage"]), ("compte", None)],
    "fournisseur": [("fournisseur", None), ("compte", None)],
    "resident": [("resident", None), ("compte", None)],
    "admin": [("ensemble", ["Tableau de bord"]), ("administration", None), ("structure", None),
              ("planification", ["Bottin de recettes", "Règles de composition"]),
              ("approvisionnement", ["Catalogue des denrées", "Prix et contrats"]), ("compte", None)],
}

UTILISATEURS = {
    "conseiller": "Julie Gagnon · Conseillère",
    "contrats": "Paul Roy · Gestion de contrats",
    "chef": "Marc Tremblay · Chef cuisinier",
    "gerant": "Sonia Côté · Gérante",
    "fournisseur": "Luc Bélanger · Fournisseur",
    "resident": "Alex Morin",
    "admin": "Nadia Pelletier · Administratrice",
}


def liens_du_role(role):
    for cle, retenus in NAVIGATION[role]:
        libelle, liens = GROUPES[cle]
        yield libelle, [lien for lien in liens if retenus is None or lien in retenus]


def icone_menu(t: Toile, x, y):
    for dy in (-6, 0, 6):
        t.ligne(x, y + dy, x + 18, y + dy, "trait-bl")


def barre_laterale(t: Toile, role, lien_actif, largeur=256, y=60):
    t.rect(0, y, largeur, t.hauteur - y, "entete")
    cy = y + 12
    for libelle, liens in liens_du_role(role):
        ouvert = lien_actif in liens
        t.texte(20, cy + 27, libelle.upper(), "bl", 12.5, True, max_l=largeur - 60)
        if ouvert:
            t.chemin(f"M{largeur - 34} {cy + 25} L{largeur - 29} {cy + 19} L{largeur - 24} {cy + 25}", "trait-bl")
        else:
            chevron(t, largeur - 29, cy + 22, "trait-bl")
        cy += CIBLE
        if not ouvert:
            continue
        for lien_nav in liens:
            if lien_nav == lien_actif:
                t.rect(12, cy, largeur - 24, CIBLE, "actif", 6)
                t.rect(12, cy, 4, CIBLE, "accent")
            t.texte(30, cy + 27, lien_nav, "bl", 15, lien_nav == lien_actif, max_l=largeur - 50)
            cy += CIBLE
        cy += 4
    if cy > t.hauteur:
        t.debordements.append(f"{t.nom} : barre latérale de {cy} px")


def coque_portable(t: Toile, role, lien_actif, fil, titre, sous_titre=None, site="Site : Tous mes sites",
                   actions=None) -> dict:
    """Portable 1280 px : bandeau de 60 px dans le flux, barre latérale de 16 rem, fil d'Ariane, titre de niveau 1.

    `actions` : commandes de la page, alignées à droite du titre ; le titre et le sous-titre s'arrêtent avant elles.
    """
    t.rect(0, 0, t.largeur, t.hauteur, "page")
    t.rect(0, 0, t.largeur, 60, "entete")
    bouton(t, 16, 8, "", "e", l=96)
    icone_menu(t, 28, 30)
    t.texte(56, 35, "Menu", "bl", 15, True)
    t.texte(128, 37, "VinaFoodService", "bl", 20, True)
    x = 310
    if site:
        largeur = largeur_texte(site, 14, True) + 56
        t.rect(x, 8, largeur, CIBLE, "btn-e", 6)
        t.texte(x + 16, 35, site, "bl", 14, True)
        chevron(t, x + largeur - 22, 30, "trait-bl")
    # VF-56 : compteur des avis non lus, lien bordé du bandeau vers « Mes avis », avant « Aide » (ADR 0184).
    x_debut = boutons_droite(t, t.largeur - 16, 8, [("2 avis non lus", "e"), ("Aide", "e"), ("Déconnexion", "e")], taille=14)
    t.texte(x_debut - 16, 35, UTILISATEURS[role], "bl", 14, False, "end")
    barre_laterale(t, role, lien_actif)
    x0 = 272
    fin_titre = t.largeur - 16
    if actions:
        fin_titre = boutons_droite(t, t.largeur - 16, 100, actions) - 24
    t.texte(x0, 88, "  /  ".join(fil), "s", 14)
    t.texte(x0, 126, titre, "ti", 26, True, max_l=fin_titre - x0)
    y = 140
    if sous_titre:
        t.texte(x0, 156, sous_titre, "s", 15, max_l=fin_titre - x0)
        y = 172
    return {"x": x0, "y": y, "l": t.largeur - x0 - 16}


ETATS_SYNCHRO = {
    "hors_ligne": ("attention", "Hors ligne", "Réessayer"),
    "en_ligne": ("succes", "En ligne", "Synchroniser"),
    "synchro": ("info", "Synchronisation en cours", None),
    "conflit": ("erreur", "Conflit à résoudre", "Résoudre"),
}


def icone_synchro(t: Toile, x, y, etat, genre):
    """Pictogramme de connexion doublant le texte : nuage barré hors ligne, coche en ligne, flèches en cours, ! en conflit."""
    t.chemin(f"M{x - 12} {y + 6} a7 7 0 0 1 3 -13 a9 9 0 0 1 17 2 a6 6 0 0 1 4 11 z", f"b-{genre}")
    if etat == "hors_ligne":
        t.ligne(x - 14, y - 12, x + 16, y + 12, f"b-{genre}")
    elif etat == "en_ligne":
        t.chemin(f"M{x - 5} {y} L{x - 1} {y + 4} L{x + 6} {y - 4}", f"b-{genre}")
    elif etat == "synchro":
        t.chemin(f"M{x - 5} {y - 2} a5 5 0 1 1 1 6", f"b-{genre}")
    else:
        t.texte(x, y + 4, "!", f"c-{genre}", 14, True, "middle")


def coque_tablette(t: Toile, titre, fil, etat="hors_ligne", detail="", sous_titre=None, site="Camp Lac-Vert",
                   role="chef") -> dict:
    """Tablette 768 px (portrait) : bandeau, barre d'état de connexion et de synchronisation toujours visible, menu replié."""
    t.rect(0, 0, t.largeur, t.hauteur, "page")
    t.rect(0, 0, t.largeur, 64, "entete")
    bouton(t, 16, 6, "", "e", l=104, h=52)
    icone_menu(t, 30, 32)
    t.texte(58, 38, "Menu", "bl", 16, True)
    # VF-56, VF-77 (VF-84) : comme le bandeau du client, compteur des avis non lus (lien bordé vers « Mes avis », nombre poussé
    # par le serveur), puis « Aide » et « Déconnexion », rangés à droite.
    x_debut = boutons_droite(t, t.largeur - 16, 6, [("2 avis non lus", "e"), ("Aide", "e"), ("Déconnexion", "e")], h=52,
                             taille=14)
    t.texte(136, 30, "VinaFoodService", "bl", 18, True, max_l=x_debut - 16 - 136)
    t.texte(136, 50, site + " · " + UTILISATEURS[role].split(" · ")[0], "bl", 13, max_l=x_debut - 16 - 136)
    genre, libelle, action = ETATS_SYNCHRO[etat]
    t.rect(0, 64, t.largeur, 64, f"f-{genre}")
    t.ligne(0, 128, t.largeur, 128, f"b-{genre}")
    icone_synchro(t, 36, 96, etat, genre)
    t.texte(64, 92, libelle, f"c-{genre}", 16, True)
    t.texte(64, 114, detail, "", 13.5, max_l=t.largeur - 64 - (180 if action else 24))
    if action:
        bouton(t, t.largeur - 16 - 150, 70, action, "s", h=52, l=150)
    x0 = 24
    t.texte(x0, 156, "  /  ".join(fil), "s", 14)
    t.texte(x0, 192, titre, "ti", 26, True, max_l=t.largeur - 48)
    y = 206
    if sous_titre:
        t.texte(x0, 222, sous_titre, "s", 15, max_l=t.largeur - 48)
        y = 238
    return {"x": x0, "y": y, "l": t.largeur - 48}


def coque_telephone(t: Toile, titre, sous_titre=None, role="resident") -> dict:
    """Téléphone 390 px : bandeau compact sur deux lignes, menu replié, une colonne, modales plein écran.

    Comme le bandeau du client (VF-56, VF-77 ; VF-84) : le compteur des avis non lus, « Aide » et « Déconnexion » passent sous le
    titre plutôt que de le recouvrir.
    """
    bas = 112
    t.rect(0, 0, t.largeur, t.hauteur, "page")
    t.rect(0, 0, t.largeur, bas, "entete")
    bouton(t, 12, 8, "", "e", l=96)
    icone_menu(t, 24, 30)
    t.texte(52, 35, "Menu", "bl", 15, True)
    t.texte(120, 36, "VinaFoodService", "bl", 17, True, max_l=t.largeur - 12 - 120)
    boutons_droite(t, t.largeur - 12, 60, [("1 avis non lu", "e"), ("Aide", "e"), ("Déconnexion", "e")], taille=14)
    t.texte(16, bas + 38, titre, "ti", 24, True, max_l=t.largeur - 32)
    y = bas + 52
    if sous_titre:
        t.texte(16, bas + 68, sous_titre, "s", 14, max_l=t.largeur - 32)
        y = bas + 82
    return {"x": 16, "y": y, "l": t.largeur - 32}
