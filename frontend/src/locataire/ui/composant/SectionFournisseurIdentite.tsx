import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import type { FournisseurIdentiteTenant } from "../../domaine/modele/Locataire";

interface Proprietes {
  readonly fournisseur: FournisseurIdentiteTenant | null | undefined;
  readonly erreur: unknown;
  readonly onModifier: () => void;
}

/** Fournisseur d'identité du tenant (MT-12 a, UI-74) : ses utilisateurs se connectent par lui ; modification en modale. */
export function SectionFournisseurIdentite({ fournisseur, erreur, onModifier }: Proprietes) {
  const { t } = useTranslation();
  return (
    <section aria-labelledby="titre-fournisseur">
      <h2 id="titre-fournisseur">{t("plateforme.fournisseur.titre")}</h2>
      <p>{t("plateforme.fournisseur.explication")}</p>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      {fournisseur === null && <p>{t("plateforme.fournisseur.aucun")}</p>}
      {fournisseur != null && (
        <dl>
          <div><dt>{t("plateforme.fournisseur.emetteur")}</dt><dd>{fournisseur.emetteur}</dd></div>
          <div><dt>{t("plateforme.fournisseur.clientId")}</dt><dd>{fournisseur.clientId}</dd></div>
          <div><dt>{t("plateforme.fournisseur.audience")}</dt><dd>{fournisseur.audience}</dd></div>
          <div><dt>{t("plateforme.fournisseur.etendue")}</dt><dd>{fournisseur.etendue}</dd></div>
          <div><dt>{t("plateforme.fournisseur.revendicationSujet")}</dt><dd>{fournisseur.revendicationSujet}</dd></div>
          <div><dt>{t("plateforme.fournisseur.liste")}</dt><dd>{t(fournisseur.estVisibleAuChoix ? "plateforme.fournisseur.visible" : "plateforme.fournisseur.masquee")}</dd></div>
          <div><dt>{t("plateforme.fournisseur.etat")}</dt><dd>{t(fournisseur.estActif ? "plateforme.fournisseur.actif" : "plateforme.fournisseur.inactif")}</dd></div>
        </dl>
      )}
      {fournisseur !== undefined && <button type="button" onClick={onModifier}>{t("plateforme.fournisseur.modifier")}</button>}
    </section>
  );
}
