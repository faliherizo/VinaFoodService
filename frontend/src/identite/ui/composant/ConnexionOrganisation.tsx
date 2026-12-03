import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useFournisseurIdentite } from "../../application/cas-utilisation/useFournisseurIdentite";
import { useDisponibiliteFournisseur } from "../../application/cas-utilisation/useConnexionOrganisation";
import type { OrganisationConnexion } from "../../domaine/modele/Connexion";

interface Proprietes {
  readonly retour: string;
  /** Organisation atteinte par son lien direct (MT-12 a) ; absente : fournisseur de démonstration (ST-14). */
  readonly organisation?: OrganisationConnexion;
}

/**
 * Connexion par le compte de l'organisation : redirige vers la page de connexion de son fournisseur d'identité (Entra ID, AD FS,
 * Keycloak fédéré à l'annuaire, ADR 0026 et 0036). Sans organisation, proposée seulement si le fournisseur de démonstration répond.
 */
export function ConnexionOrganisation({ retour, organisation }: Proprietes) {
  const { t } = useTranslation();
  const fournisseur = useFournisseurIdentite();
  const disponible = useDisponibiliteFournisseur();
  const [estEnCours, setEstEnCours] = useState(false);
  const [estEnEchec, setEstEnEchec] = useState(false);
  if (organisation === undefined && disponible.data !== true) return null;
  const ouvrir = () => {
    setEstEnCours(true);
    setEstEnEchec(false);
    fournisseur.adresseConnexion(retour, organisation?.cible).then((adresse) => { window.location.assign(adresse); }, () => {
      setEstEnCours(false);
      setEstEnEchec(true);
    });
  };
  return (
    <section aria-labelledby="titre-organisation">
      <h2 id="titre-organisation">{organisation === undefined ? t("connexion.organisation.titre") : organisation.nom}</h2>
      <p>{t(organisation === undefined ? "connexion.organisation.explication" : "connexion.organisation.explicationFournisseur")}</p>
      {estEnEchec && <p role="alert">{t("connexion.organisation.indisponible")}</p>}
      <button type="button" className="principal" disabled={estEnCours} onClick={ouvrir}>{t("connexion.organisation.bouton")}</button>
    </section>
  );
}
