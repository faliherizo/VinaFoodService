import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAffecter } from "../../application/cas-utilisation/useAffectations";
import type { Installation } from "../../domaine/modele/Installation";
import { sitesAffectables, type Partenaire } from "../../domaine/modele/Partenaire";

interface Proprietes {
  readonly partenaire: Partenaire;
  /** Sites actifs du tenant : seul un site actif au premier jour reçoit une affectation. */
  readonly installations: readonly Installation[];
  readonly onFermer: () => void;
}

/** Affectation d'un prestataire à un site pour une période (VF-01b, CA-2 et CA-3). */
export function ModaleAffectation({ partenaire, installations, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const affectation = useAffecter(partenaire.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    affectation.mutate({ installationId: valeurDuChamp(donnees, "installationId"), debut: valeurDuChamp(donnees, "debut"),
      fin: valeurDuChamp(donnees, "fin") }, { onSuccess: onFermer });
  };
  const sites = sitesAffectables(installations).map((installation) => ({
    valeur: installation.id, libelle: `${installation.code} — ${installation.nom}` }));
  return (
    <ModaleDialogue titre={t("organisation.partenaires.affectation.titre", { nom: partenaire.nom })} onFermer={onFermer}>
      {affectation.isError && <AlerteErreur erreur={affectation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("organisation.partenaires.affectation.site")} nom="installationId" options={sites}
          optionVide={t("organisation.partenaires.affectation.choisirSite")} aide={t("organisation.partenaires.affectation.aideSite")}
          erreur={affectation.error} />
        <ChampFormulaire libelle={t("organisation.partenaires.affectation.debut")} nom="debut" type="date" erreur={affectation.error} />
        <ChampFormulaire libelle={t("organisation.partenaires.affectation.fin")} aide={t("organisation.partenaires.affectation.aideFin")}
          nom="fin" type="date" erreur={affectation.error} />
        <button type="submit" disabled={affectation.isPending}>{t("organisation.partenaires.affectation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
