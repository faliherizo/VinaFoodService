import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { useOrganisationsListees } from "../../application/cas-utilisation/useConnexion";

/**
 * Choix de l'organisation avant la connexion (MT-12 b, UI-75) : liste déroulante des seules organisations que l'éditeur a rendues
 * visibles, puis lien direct de l'organisation choisie, qui mène à son fournisseur d'identité. Aucune organisation visible : rien.
 */
export function ChoixOrganisation({ retour }: { readonly retour: string }) {
  const { t } = useTranslation();
  const naviguer = useNavigate();
  const organisations = useOrganisationsListees();
  if (organisations.data === undefined || organisations.data.length === 0) return null;
  const choisir = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const code = valeurDuChamp(new FormData(evenement.currentTarget), "organisation");
    if (code === "") return;
    void naviguer(`/connexion?${new URLSearchParams({ organisation: code, retour }).toString()}`);
  };
  return (
    <section aria-labelledby="titre-choix-organisation">
      <h2 id="titre-choix-organisation">{t("connexion.choix.titre")}</h2>
      <p>{t("connexion.choix.explication")}</p>
      <form onSubmit={choisir} noValidate>
        <ChampSelection libelle={t("connexion.choix.organisation")} nom="organisation" erreur={null} optionVide={t("connexion.choix.vide")}
          options={organisations.data.map((organisation) => ({ valeur: organisation.code, libelle: organisation.nom }))} />
        <button type="submit" className="principal">{t("connexion.choix.continuer")}</button>
      </form>
    </section>
  );
}
