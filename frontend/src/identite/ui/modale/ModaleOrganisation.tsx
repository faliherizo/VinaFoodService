import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useChoisirOrganisation } from "../../application/cas-utilisation/useCommandesAcces";
import { useOrganisationsRattachables, useOrganisationUtilisateur } from "../../application/cas-utilisation/useLecturesAcces";
import type { OrganisationRattachable, Utilisateur } from "../../domaine/modele/Acces";

interface Proprietes {
  readonly utilisateur: Utilisateur;
  readonly onFermer: () => void;
}

/** Libellé d'une organisation, avec sa nature traduite. */
function useLibelleOrganisation(): (organisation: OrganisationRattachable) => string {
  const { t } = useTranslation();
  return (organisation) => t("identite.organisation.option", { code: organisation.code, nom: organisation.nom,
    nature: t(`identite.organisation.nature.${organisation.nature}`) });
}

/** Organisation actuelle, lue à l'ouverture et dite en toutes lettres. */
function OrganisationActuelle({ actuelle, organisations }: { readonly actuelle: string | null;
  readonly organisations: readonly OrganisationRattachable[]; }) {
  const { t } = useTranslation();
  const libelle = useLibelleOrganisation();
  const trouvee = organisations.find((organisation) => organisation.id === actuelle);
  const texte = actuelle === null ? t("identite.organisation.donneurOrdre")
    : trouvee === undefined ? t("identite.organisation.inconnue") : libelle(trouvee);
  return <p>{t("identite.organisation.actuelle", { organisation: texte })}</p>;
}

/** Choix de l'organisation partenaire d'un utilisateur, ou retour au donneur d'ordre (VF-01c, CA-1 et CA-7, ADR 0101). */
export function ModaleOrganisation({ utilisateur, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const libelle = useLibelleOrganisation();
  const actuelle = useOrganisationUtilisateur(utilisateur.id);
  const organisations = useOrganisationsRattachables();
  const choix = useChoisirOrganisation(utilisateur.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const choisie = valeurDuChamp(new FormData(evenement.currentTarget), "partenaireId");
    choix.mutate(choisie === "" ? null : choisie, { onSuccess: onFermer });
  };
  const erreurLecture = actuelle.error ?? organisations.error;
  return (
    <ModaleDialogue titre={t("identite.organisation.titre", { nom: utilisateur.nomAffiche })} onFermer={onFermer}>
      <p>{t("identite.organisation.explication")}</p>
      {erreurLecture !== null && <AlerteErreur erreur={erreurLecture} />}
      {(actuelle.isPending || organisations.isPending) && erreurLecture === null && <p role="status">{t("commun.chargement")}</p>}
      {actuelle.isSuccess && organisations.isSuccess && (
        <>
          <OrganisationActuelle actuelle={actuelle.data} organisations={organisations.data} />
          {choix.isError && <AlerteErreur erreur={choix.error} />}
          <form onSubmit={soumettre} noValidate>
            <ChampSelection libelle={t("identite.organisation.champ")} nom="partenaireId" erreur={choix.error}
              optionVide={t("identite.organisation.donneurOrdre")} valeurInitiale={actuelle.data ?? ""} aide={t("identite.organisation.aide")}
              options={organisations.data.map((organisation) => ({ valeur: organisation.id, libelle: libelle(organisation) }))} />
            <button type="submit" disabled={choix.isPending}>{t("identite.organisation.enregistrer")}</button>
          </form>
        </>
      )}
    </ModaleDialogue>
  );
}
