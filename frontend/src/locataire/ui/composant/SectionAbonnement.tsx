import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import type { Abonnement } from "../../domaine/modele/Locataire";
import { licencesEnSus } from "../../domaine/regle/offres";

interface Proprietes {
  readonly abonnement: Abonnement | undefined;
  readonly erreur: unknown;
  readonly onAttribuer: () => void;
}

/** Abonnement du tenant (MT-10 b, CA-5, UI-56) : offre souscrite, licences actives, incluses, en sus et plafond. */
export function SectionAbonnement({ abonnement, erreur, onAttribuer }: Proprietes) {
  const { t } = useTranslation();
  return (
    <section aria-labelledby="titre-abonnement">
      <h2 id="titre-abonnement">{t("plateforme.abonnement.titre")}</h2>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      {abonnement !== undefined && (
        <>
          <dl>
            <div><dt>{t("plateforme.abonnement.offre")}</dt>
              <dd>{abonnement.offre === null ? t("plateforme.abonnement.aucune") : `${abonnement.offre.nom} (${abonnement.offre.code})`}</dd></div>
            <div><dt>{t("plateforme.abonnement.licencesActives")}</dt><dd>{abonnement.licencesActives}</dd></div>
            {abonnement.offre !== null && (
              <>
                <div><dt>{t("plateforme.offres.licencesIncluses")}</dt><dd>{abonnement.offre.licencesIncluses}</dd></div>
                <div><dt>{t("plateforme.abonnement.enSus")}</dt><dd>{licencesEnSus(abonnement)}</dd></div>
                <div><dt>{t("plateforme.offres.plafond")}</dt>
                  <dd>{abonnement.offre.plafondLicences ?? t("plateforme.offres.sansPlafond")}</dd></div>
              </>
            )}
          </dl>
          <button type="button" onClick={onAttribuer}>{t("plateforme.abonnement.attribuer")}</button>
        </>
      )}
    </section>
  );
}
