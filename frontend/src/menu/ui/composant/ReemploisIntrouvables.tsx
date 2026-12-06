import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { ReemploiIntrouvable } from "../../domaine/modele/Recommandation";
import { ListeFacteursRecommandation } from "./ListeFacteursRecommandation";

interface Proprietes {
  readonly introuvables: readonly ReemploiIntrouvable[];
}

/** Surplus sans réemploi trouvé (EF-48) : chacun avec la suite conseillée (« congeler avant le … ») et ses facteurs. */
export function ReemploisIntrouvables({ introuvables }: Proprietes) {
  const { t, i18n } = useTranslation();
  if (introuvables.length === 0) return null;
  return (
    <section aria-labelledby="titre-reemplois-introuvables" className="carte-a-utiliser">
      <h3 id="titre-reemplois-introuvables">{t("menu.recommandation.introuvables.titre")}</h3>
      <ul className="liste-a-utiliser">
        {introuvables.map((introuvable) => (
          <li key={introuvable.surplusId}>
            <p>
              <strong>{t("menu.recommandation.introuvables.surplus", { nom: introuvable.nom,
                portions: formaterNombre(introuvable.portions, i18n.language) })}</strong>
              {introuvable.congelerAvant !== null && (
                <> — {t("menu.recommandation.introuvables.congelerAvant",
                  { date: formaterDateCivile(introuvable.congelerAvant, i18n.language) })}</>
              )}
            </p>
            <ListeFacteursRecommandation facteurs={introuvable.facteurs} t={t} langue={i18n.language} />
          </li>
        ))}
      </ul>
    </section>
  );
}
