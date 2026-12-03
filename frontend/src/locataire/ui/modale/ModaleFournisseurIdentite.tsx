import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { FournisseurIdentiteTenant } from "../../domaine/modele/Locataire";

/** Valeurs proposées pour un premier fournisseur : sujet immuable « oid » (Entra ID), actif. */
const NOUVEAU: FournisseurIdentiteTenant = { emetteur: "", adresseCles: "", clientId: "", audience: "", etendue: "",
  revendicationSujet: "oid", estActif: true, estVisibleAuChoix: false };

interface Proprietes {
  readonly fournisseur: FournisseurIdentiteTenant | null;
  readonly erreur: unknown;
  readonly enCours: boolean;
  readonly onEnregistrer: (fournisseur: FournisseurIdentiteTenant) => void;
  readonly onFermer: () => void;
}

/**
 * Fournisseur d'identité d'un tenant (MT-12 a, règle 1) : émetteur et adresse des clés en HTTPS, client public, audience et étendue de
 * l'API, revendication immuable du sujet (Entra ID : « oid »). Aucun secret n'est saisi.
 */
export function ModaleFournisseurIdentite({ fournisseur, erreur, enCours, onEnregistrer, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const initial = fournisseur ?? NOUVEAU;
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const champ = (nom: string) => valeurDuChamp(donnees, nom).trim();
    onEnregistrer({ emetteur: champ("emetteur"), adresseCles: champ("adresseCles"), clientId: champ("clientId"), audience: champ("audience"),
      etendue: champ("etendue"), revendicationSujet: champ("revendicationSujet"), estActif: donnees.get("estActif") !== null,
      estVisibleAuChoix: donnees.get("estVisibleAuChoix") !== null });
  };
  return (
    <ModaleDialogue titre={t("plateforme.fournisseur.titreModale")} onFermer={onFermer}>
      {erreur !== null && <AlerteErreur erreur={erreur} />}
      <form onSubmit={enregistrer} noValidate>
        <ChampFormulaire libelle={t("plateforme.fournisseur.emetteur")} nom="emetteur" erreur={erreur} aide={t("plateforme.fournisseur.aideEmetteur")}
          valeurInitiale={initial.emetteur} />
        <ChampFormulaire libelle={t("plateforme.fournisseur.adresseCles")} nom="adresseCles" erreur={erreur}
          aide={t("plateforme.fournisseur.aideCles")} valeurInitiale={initial.adresseCles} />
        <ChampFormulaire libelle={t("plateforme.fournisseur.clientId")} nom="clientId" erreur={erreur} valeurInitiale={initial.clientId} />
        <ChampFormulaire libelle={t("plateforme.fournisseur.audience")} nom="audience" erreur={erreur}
          aide={t("plateforme.fournisseur.aideAudience")} valeurInitiale={initial.audience} />
        <ChampFormulaire libelle={t("plateforme.fournisseur.etendue")} nom="etendue" erreur={erreur}
          aide={t("plateforme.fournisseur.aideEtendue")} valeurInitiale={initial.etendue} />
        <ChampSelection libelle={t("plateforme.fournisseur.revendicationSujet")} nom="revendicationSujet" erreur={erreur}
          valeurInitiale={initial.revendicationSujet}
          options={[{ valeur: "oid", libelle: t("plateforme.fournisseur.oid") }, { valeur: "sub", libelle: t("plateforme.fournisseur.sub") }]} />
        <label className="case"><input type="checkbox" name="estActif" defaultChecked={initial.estActif} />{t("plateforme.fournisseur.actif")}</label>
        <label className="case"><input type="checkbox" name="estVisibleAuChoix" defaultChecked={initial.estVisibleAuChoix} />
          {t("plateforme.fournisseur.visibleAuChoix")}</label>
        <div className="actions">
          <button type="submit" className="principal" disabled={enCours}>{t("plateforme.fournisseur.enregistrer")}</button>
          <button type="button" onClick={onFermer}>{t("commun.annuler")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
