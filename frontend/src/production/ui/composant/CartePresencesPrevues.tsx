import type { UseQueryResult } from "@tanstack/react-query";
import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import type { RecommandationRepas } from "../../domaine/modele/Recommandation";

interface Proprietes {
  readonly repas: string;
  readonly recommandation: UseQueryResult<RecommandationRepas>;
}

/**
 * Carte « Présences prévues » du repas (VF-18, fiche 02) : la base des quantités recommandées et son intervalle ; un repas non
 * prévu ou sans menu approuvé le dit. Une lecture en échec s'annonce sans empêcher la saisie de la production.
 */
export function CartePresencesPrevues({ repas, recommandation }: Proprietes) {
  const { t, i18n } = useTranslation();
  const nombre = (valeur: number) => formaterNombre(valeur, i18n.language);
  if (recommandation.isPending) return <p role="status">{t("production.recommande.chargement")}</p>;
  if (recommandation.isError) return <AlerteErreur erreur={recommandation.error} />;
  const { presences, menuPublie } = recommandation.data;
  return (
    <section aria-labelledby="titre-presences-prevues" className="carte-presences">
      <h3 id="titre-presences-prevues">
        {presences === null ? t("production.recommande.presencesInconnues", { repas })
          : t("production.recommande.presences", { repas, nombre: nombre(presences.prevision) })}
      </h3>
      {presences !== null && (
        <p>{t("production.recommande.intervalle", { minimum: nombre(presences.minimum), maximum: nombre(presences.maximum) })}
          {presences.repli && ` ${t("production.recommande.presencesRepli")}`}</p>
      )}
      {!menuPublie && <p>{t("production.recommande.menuNonPublie")}</p>}
    </section>
  );
}
