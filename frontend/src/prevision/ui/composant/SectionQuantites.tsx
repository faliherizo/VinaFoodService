import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useQuantites } from "../../application/cas-utilisation/useQuantites";
import type { TypePrevision } from "../../domaine/modele/Prevision";
import type { QuantiteRecommandee, QuantitesRepas } from "../../domaine/modele/Quantites";
import { libelleType } from "../../domaine/regle/prevision";
import { TableauQuantites } from "./TableauQuantites";

/** Repas dont les quantités sont affichées : celui choisi dans le tableau des présences. */
export interface RepasChoisi {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
}

interface Proprietes {
  readonly repas: RepasChoisi;
  readonly typesRepas: readonly TypePrevision[];
  readonly onPourquoi: (nomMets: string, quantite: QuantiteRecommandee) => void;
}

type Traduction = ReturnType<typeof useTranslation>["t"];

/** Ce que le repas permet : aucune présence prévue, aucun mets, ou le tableau des quantités. */
function Contenu({ reponse, legende, onPourquoi, t }: {
  readonly reponse: QuantitesRepas; readonly legende: string; readonly onPourquoi: (nomMets: string, quantite: QuantiteRecommandee) => void; readonly t: Traduction;
}) {
  if (reponse.frequentation === null) return <p>{t("quantites.aucunePresence")}</p>;
  if (reponse.mets.length === 0) return <p>{t("quantites.aucunMets")}</p>;
  return <TableauQuantites mets={reponse.mets} legende={legende} onPourquoi={onPourquoi} />;
}

/**
 * « Quantités recommandées » du repas choisi (VF-18, EF-25, fiche 11) : présences prévues de départ, stratégie et sa version,
 * déduction des surplus, puis la quantité de chaque mets du menu approuvé, expliquée.
 */
export function SectionQuantites({ repas, typesRepas, onPourquoi }: Proprietes) {
  const { t, i18n } = useTranslation();
  const quantites = useQuantites({ siteId: repas.siteId, typeRepasId: repas.typeRepasId, jour: repas.jour, recettes: [] });
  const nomRepas = libelleType(typesRepas, repas.typeRepasId, i18n.language);
  const date = formaterDateCivile(repas.jour, i18n.language);
  const nombre = (valeur: number) => formaterNombre(valeur, i18n.language);
  return (
    <section aria-labelledby="titre-quantites" aria-live="polite">
      <h2 id="titre-quantites">{t("quantites.titre", { repas: nomRepas, date })}</h2>
      {quantites.isPending && <p role="status">{t("commun.chargement")}</p>}
      {quantites.isError && <AlerteErreur erreur={quantites.error} />}
      {quantites.isSuccess && (
        <>
          <p>{t("quantites.sousTitre", { strategie: t(`quantites.strategie.${quantites.data.strategie}`,
            { defaultValue: quantites.data.strategie }), version: quantites.data.version })}</p>
          {quantites.data.frequentation !== null && (
            <p>{t("quantites.base", { prevision: nombre(quantites.data.frequentation.prevision),
              minimum: nombre(quantites.data.frequentation.minimum), maximum: nombre(quantites.data.frequentation.maximum) })}</p>
          )}
          <p>{t(quantites.data.deduireSurplus ? "quantites.surplusDeduits" : "quantites.surplusNonDeduits")}</p>
          {!quantites.data.menuPublie && <p>{t("quantites.menuNonPublie")}</p>}
          <Contenu reponse={quantites.data} legende={t("quantites.legende", { repas: nomRepas, date })} onPourquoi={onPourquoi} t={t} />
        </>
      )}
    </section>
  );
}
