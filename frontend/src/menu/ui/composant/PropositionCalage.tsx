import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useCalage } from "../../application/cas-utilisation/useReferencesMenu";

interface Proprietes {
  readonly siteId: string;
  readonly debut: string;
  readonly onAppliquer: (duree: number) => void;
}

/**
 * Durée proposée pour le site et le premier jour, avec ses facteurs (EF-17, ADR 0104) : séjour le plus long des cédules en
 * vigueur, arrondi au multiple de 7, et cédules prises en compte. Annoncée sans déplacer le focus (région polie).
 */
export function PropositionCalage({ siteId, debut, onAppliquer }: Proprietes) {
  const { t } = useTranslation();
  const calage = useCalage(siteId, debut);
  if (siteId === "" || debut === "") return <p aria-live="polite">{t("menu.calage.choisir")}</p>;
  if (calage.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (calage.isError) return <AlerteErreur erreur={calage.error} />;
  const { dureeProposee, sejourLePlusLong, rotations } = calage.data;
  if (dureeProposee === null || sejourLePlusLong === null) return <p aria-live="polite">{t("menu.calage.aucuneCedule")}</p>;
  return (
    <section aria-labelledby="titre-calage" aria-live="polite">
      <h3 id="titre-calage">{t("menu.calage.titre")}</h3>
      <p>{t("menu.calage.proposee", { count: dureeProposee })}</p>
      <p>{t("menu.calage.explication", { count: sejourLePlusLong })}</p>
      <ul aria-label={t("menu.calage.rotations")}>
        {rotations.map((rotation) => (
          <li key={rotation.contingentId}>
            {t("menu.calage.rotation", { nom: rotation.nom, presents: rotation.joursPresents, absents: rotation.joursAbsents })}
          </li>
        ))}
      </ul>
      <button type="button" onClick={() => onAppliquer(dureeProposee)}>{t("menu.calage.appliquer", { count: dureeProposee })}</button>
    </section>
  );
}
