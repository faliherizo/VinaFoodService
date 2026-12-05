# ADR 0118 — Valeur nutritive de la recette : unité « gramme » désignée par le tenant, somme à la lecture, arrondis d'étiquetage

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VF-05b](../stories/VF-05b.md) · **Exigences :** EF-30, EF-02 ;
  ENF-24, ENF-35
- **S'appuie sur :** [ADR 0108](0108-conversions-par-denree-vers-l-unite-principale.md) (conversions par denrée vers l'unité
  principale), [ADR 0113](0113-versions-de-recette-immuables-allergenes-calcules-mise-a-l-echelle.md) (version immuable),
  [ADR 0115](0115-gabarit-de-recette-substituts-declares-par-composante.md) (variante lue sans être enregistrée),
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (stratégies nommées), [ADR 0005](0005-configuration-dynamique-par-catalogues.md)

## Contexte

Le catalogue conserve les valeurs nutritives de chaque denrée « pour 100 g » ou « par portion » (EF-30, VF-02). La recette
mélange des quantités en kilogrammes, en litres ou en unités. Pour additionner la nutrition de ses ingrédients, il faut connaître
la **masse** de chacun. Or les unités sont des **données du tenant** (catalogue `unite-mesure` du gabarit : `G`, `KG`, `ML`…),
et le code ne peut pas supposer que la valeur de code `G` est un gramme (ADR 0005). EF-02 exige aussi que la substitution d'une
composante recalcule la nutrition sans créer de recette.

## Options

1. **Reconnaître le gramme par son code** (`G`). Simple, mais c'est une référence figée : un tenant qui nomme ses unités
   autrement n'aurait aucune nutrition.
2. **Masse par unité saisie sur chaque denrée** (« 1 unité = 45 g »). Précis pour les unités de compte, mais c'est déjà ce que
   font les conversions de l'ADR 0108, et cela dédouble la saisie.
3. **Le tenant désigne l'unité qui vaut un gramme** ; la masse d'un ingrédient passe par les conversions de sa denrée : masse =
   quantité × facteur(unité → principale) ÷ facteur(gramme → principale).
4. **Nutrition enregistrée** à l'activation de la version. Rapide à la lecture, mais périmée dès qu'une denrée change, et
   impossible pour une variante, qui n'est jamais enregistrée.

## Décision

**Option 3, calcul à la lecture.**
- Paramètre du bottin, un par tenant : l'**unité « gramme »**, une valeur en vigueur du catalogue des unités désigné pour les
  recettes. Il se lit avec `recette.lire` et se désigne avec `recette.approuver` (portée sur tout le tenant : il vaut pour toutes
  les recettes), sous verrou de version (`If-Match`), consigné au journal de configuration.
- Masse d'un ingrédient (en g) = quantité × facteur(unité de l'ingrédient → principale) ÷ facteur(gramme → principale) ; le
  facteur d'une unité principale vaut 1. Une denrée sans conversion vers le gramme a une **masse inconnue**.
- Densité d'un nutriment (par g) : valeur ÷ 100 pour la base `CENT_GRAMMES` ; valeur ÷ masse de la portion déclarée pour la base
  `PORTION` (portion inconvertible : masse inconnue).
- Total d'un nutriment = Σ densité × masse sur les ingrédients du **contenu effectif** (variante comprise), puis ÷ portions de
  base : valeur **par portion**, telle qu'écrite (masse crue des ingrédients, avant pertes ; les pertes ne disent pas quels
  nutriments partent). Un seul arrondi, au millième.
- **Jamais compté à 0** : un nutriment est **complet** si chaque ingrédient a une masse connue et le déclare ; sinon il est rendu
  **partiel**, avec les denrées qui manquent. Un ingrédient sans valeurs ou de masse inconnue est nommé avec sa cause.
- **Arrondi d'étiquetage** : stratégie `PolitiqueArrondiEtiquetage` (domaine `recette`), implémentation `SANTE_CANADA`, nommée
  dans la réponse. Les **pourcentages de la valeur quotidienne** viennent de la stratégie du catalogue (`SANTE_CANADA`, VF-02),
  publiée par le port `NormeNutritionnelle` ; ils se calculent sur les valeurs non arrondies.
- Le catalogue publie la nutrition de chaque denrée dans `DenreeRepertorieeVue` (lue dans la même requête que les conversions) et
  l'ordre de l'étiquette avec l'unité de chaque nutriment.

## Conséquences

- **Positives** : la nutrition suit sans délai une correction du catalogue et chaque variante ; aucune valeur figée dans le code ;
  ce qui manque est nommé (ADR 0104) plutôt que compté à 0.
- **Négatives** : le tenant doit désigner son unité « gramme » et déclarer, pour chaque denrée, une conversion vers elle (le lait
  en litres demande « 1 g = 0,00097 l ») ; sans quoi la nutrition reste partielle, et elle le dit. La valeur est celle des
  ingrédients crus, non celle du plat cuit.
- **Suivi** : nutrition « pour 100 g » du plat (masse cuite) ; arrondis du potassium, du calcium et du fer, et seuils « 0 » de
  l'étiquette, à valider avec la diététiste du client (question ouverte) ; nutrition du menu (VF-08).

## Options écartées

- **Option 1** : référence figée (ADR 0005).
- **Option 2** : dédouble les conversions de l'ADR 0108.
- **Option 4** : périmée au premier changement d'une denrée, et sans réponse pour une variante.
