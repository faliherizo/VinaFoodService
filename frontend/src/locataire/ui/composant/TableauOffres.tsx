import { useTranslation } from "react-i18next";
import type { Offre } from "../../domaine/modele/Locataire";
import { useFormatMontant } from "./useFormatMontant";

interface Proprietes {
  readonly offres: readonly Offre[];
  readonly onModifier: (offre: Offre) => void;
  readonly onTarifer: (offre: Offre) => void;
}

/** Une offre : codes de modules traduits, licences, plafond, abonnement ; boutons de modification et de tarif. */
function LigneOffre({ offre, onModifier, onTarifer }: Omit<Proprietes, "offres"> & { readonly offre: Offre }) {
  const { t } = useTranslation();
  const montant = useFormatMontant();
  const libelles = (codes: readonly string[]) => (codes.length === 0 ? "—"
    : codes.map((code) => t(`plateforme.module.${code}`, { defaultValue: code })).join(", "));
  return (
    <tr>
      <td>{offre.code}</td>
      <td>{offre.nom}</td>
      <td>{libelles(offre.modulesInclus)}</td>
      <td>{libelles(offre.modulesOptionnels)}</td>
      <td>{offre.licencesIncluses}</td>
      <td>{offre.plafondLicences ?? t("plateforme.offres.sansPlafond")}</td>
      <td>{montant(offre.tarif.abonnement)}</td>
      <td>
        <div className="actions">
          <button type="button" onClick={() => { onModifier(offre); }}
            aria-label={t("plateforme.offres.modifierNommee", { nom: offre.nom })}>{t("plateforme.offres.modifier")}</button>
          <button type="button" onClick={() => { onTarifer(offre); }}
            aria-label={t("plateforme.tarif.titreNomme", { nom: offre.nom })}>{t("plateforme.tarif.tarifer")}</button>
        </div>
      </td>
    </tr>
  );
}

/** Catalogue des offres (MT-10 b, UI-55) : modules inclus et optionnels, licences ; la modification passe par une modale. */
export function TableauOffres({ offres, onModifier, onTarifer }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table>
      <caption>{t("plateforme.offres.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("plateforme.offres.code")}</th>
          <th scope="col">{t("plateforme.offres.nom")}</th>
          <th scope="col">{t("plateforme.offres.inclus")}</th>
          <th scope="col">{t("plateforme.offres.optionnels")}</th>
          <th scope="col">{t("plateforme.offres.licencesIncluses")}</th>
          <th scope="col">{t("plateforme.offres.plafond")}</th>
          <th scope="col">{t("plateforme.tarif.abonnement")}</th>
          <th scope="col">{t("plateforme.offres.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {offres.map((offre) => <LigneOffre key={offre.id} offre={offre} onModifier={onModifier} onTarifer={onTarifer} />)}
      </tbody>
    </table>
  );
}
