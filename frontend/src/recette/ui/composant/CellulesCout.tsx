import { useTranslation } from "react-i18next";
import { formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import type { CoutRecette } from "../../domaine/modele/Cout";
import { ingredientsManquants } from "../../domaine/regle/couts";
import { MontantCout } from "./MontantCout";

/** Coûts d'une page du bottin : en cours de lecture, illisibles (`null`) ou indexés par recette. */
export interface CoutsPage {
  readonly siteId: string;
  readonly enCours: boolean;
  readonly parRecette: ReadonlyMap<string, CoutRecette> | null;
}

/** « Non disponible » : un prix manque ; le minimum et les ingrédients sans coût sont écrits (ADR 0104). */
export function CoutPartiel({ cout }: { readonly cout: CoutRecette }) {
  const { t, i18n } = useTranslation();
  const manquants = ingredientsManquants(cout, (rang) => t("recette.cout.ingredientInconnu", { rang }));
  return (
    <>
      <strong>{t("recette.cout.nonDisponible")}</strong>
      <span className="detail-ligne">{t("recette.cout.minimum")} <MontantCout valeur={cout.coutParPortion} devise={cout.devise} estMinimum /></span>
      <span className="detail-ligne">{t("recette.cout.manque", { denrees: formaterListe(manquants, i18n.language) })}</span>
    </>
  );
}

/** Coût par portion d'une ligne du bottin ; une recette sans version active n'a pas de coût. */
export function CoutPortionBottin({ cout, page }: { readonly cout: CoutRecette | undefined; readonly page: CoutsPage }) {
  const { t } = useTranslation();
  if (page.enCours) return <>{t("commun.chargement")}</>;
  if (cout === undefined) return <>{t("recette.cout.nonDisponible")}</>;
  if (cout.estPartiel) return <CoutPartiel cout={cout} />;
  return <MontantCout valeur={cout.coutParPortion} devise={cout.devise} estMinimum={false} />;
}

/** Intervalle écrit (jamais la couleur seule) ; un gabarit est « Variable » : son coût dépend de la variante servie. */
export function IntervalleBottin({ cout, estGabarit }: { readonly cout: CoutRecette | undefined; readonly estGabarit: boolean }) {
  const { t } = useTranslation();
  if (estGabarit) return <>{t("recette.cout.variable")}</>;
  if (cout === undefined || cout.estPartiel) {
    return <><span aria-hidden="true">—</span><span className="visuellement-masque">{t("recette.cout.nonDisponible")}</span></>;
  }
  return <>{t(`recette.cout.intervalle.${cout.intervalle ?? "AUCUN"}`)}</>;
}
