import { describe, expect, it, vi } from "vitest";
import { ErreurApi } from "../../domaine/erreur/ErreursApi";
import { ClientHttpFetch, nomDuFichier } from "./ClientHttpFetch";

import { SessionFactice } from "../../../test/SessionFactice";

const SESSION = new SessionFactice({ jeton: "jeton-abc", locataire: "tenant-a", portee: "locataire", permissionsPlateforme: [] });

function reponse(statut: number, corps?: unknown): Response {
  return new Response(corps === undefined ? null : JSON.stringify(corps), { status: statut });
}

describe("ClientHttpFetch", () => {
  it("envoie le jeton porteur et la langue négociée", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(200, { ok: true }));
    const client = new ClientHttpFetch(SESSION, () => "en-CA", transport);

    // Act
    await client.lire("/api/v1/x");

    // Assert
    expect(transport).toHaveBeenCalledWith("/api/v1/x", expect.objectContaining({
      method: "GET",
      headers: { Authorization: "Bearer jeton-abc", "Accept-Language": "en-CA", "Content-Type": "application/json" },
    }));
  });

  it("n'envoie aucun jeton sans session ouverte", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(200, []));
    const fermee = new SessionFactice({ jeton: "jeton-abc", locataire: "", portee: "locataire", permissionsPlateforme: [] }, false);

    // Act
    await new ClientHttpFetch(fermee, () => "fr-CA", transport).lire("/api/v1/developpement/profils");

    // Assert
    expect(transport).toHaveBeenCalledWith("/api/v1/developpement/profils", expect.objectContaining({
      headers: { "Accept-Language": "fr-CA", "Content-Type": "application/json" },
    }));
  });

  it("ferme la session sur un refus d'authentification (MT-02 ter, CA-5)", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(401, { code: "commun.securite.non-authentifie" }));
    const session = new SessionFactice({ jeton: "jeton-abc", locataire: "tenant-a", portee: "locataire", permissionsPlateforme: [] });

    // Act
    await new ClientHttpFetch(session, () => "fr-CA", transport).lire("/api/v1/x").catch(() => undefined);

    // Assert
    expect(session.estOuverte()).toBe(false);
    expect(session.motifFermeture()).toBe("expiree");
  });

  it("sérialise le corps d'un envoi", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(200, { ok: true }));

    // Act
    await new ClientHttpFetch(SESSION, () => "fr-CA", transport).envoyer("/api/v1/x", { motif: "m" });

    // Assert
    expect(transport).toHaveBeenCalledWith("/api/v1/x", expect.objectContaining({ method: "POST", body: "{\"motif\":\"m\"}" }));
  });

  it("remplace une ressource par un PUT dont le corps est sérialisé", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(204));

    // Act
    const resultat = await new ClientHttpFetch(SESSION, () => "fr-CA", transport).remplacer("/api/v1/x", { libelles: { "fr-CA": "L" } });

    // Assert
    expect(resultat).toBeUndefined();
    expect(transport).toHaveBeenCalledWith("/api/v1/x",
      expect.objectContaining({ method: "PUT", body: "{\"libelles\":{\"fr-CA\":\"L\"}}" }));
  });

  it("dépose un fichier tel quel, avec son type de contenu", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(201, { id: "l-1" }));
    const fichier = new Blob(["code_produit;prix\n"], { type: "text/csv" });

    // Act
    const resultat = await new ClientHttpFetch(SESSION, () => "fr-CA", transport).deposer("/api/v1/x", fichier, "text/csv");

    // Assert
    expect(resultat).toEqual({ id: "l-1" });
    expect(transport).toHaveBeenCalledWith("/api/v1/x", expect.objectContaining({ method: "POST", body: fichier,
      headers: { Authorization: "Bearer jeton-abc", "Accept-Language": "fr-CA", "Content-Type": "text/csv" } }));
  });

  it("supprime une ressource par un DELETE sans corps (204)", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(204));

    // Act
    await new ClientHttpFetch(SESSION, () => "fr-CA", transport).supprimer("/api/v1/x/1");

    // Assert
    expect(transport).toHaveBeenCalledWith("/api/v1/x/1", expect.objectContaining({ method: "DELETE" }));
  });

  it("convertit le refus d'une suppression en ErreurApi", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(404, { code: "commun.ressource.introuvable" }));

    // Act & Assert
    await expect(new ClientHttpFetch(SESSION, () => "fr-CA", transport).supprimer("/api/v1/x/1")).rejects.toMatchObject({
      statut: 404, code: "commun.ressource.introuvable" });
  });

  it("envoie un objet vide quand il n'y a pas de corps", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(204));

    // Act
    const resultat = await new ClientHttpFetch(SESSION, () => "fr-CA", transport).envoyer("/api/v1/x");

    // Assert
    expect(resultat).toBeUndefined();
    expect(transport).toHaveBeenCalledWith("/api/v1/x", expect.objectContaining({ body: "{}" }));
  });

  it("accepte une création sans corps (201) comme un succès sans résultat", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(201));

    // Act
    const resultat = await new ClientHttpFetch(SESSION, () => "fr-CA", transport).envoyer("/api/v1/x", { motif: "m" });

    // Assert
    expect(resultat).toBeUndefined();
  });

  it("convertit un problème RFC 9457 en ErreurApi", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(400, {
      code: "commun.validation.invalide", erreurs: [{ champ: "libelles", code: "referentiel.libelles.francais-requis" }],
    }));

    // Act & Assert
    await expect(new ClientHttpFetch(SESSION, () => "fr-CA", transport).lire("/api/v1/x")).rejects.toEqual(
      new ErreurApi(400, "commun.validation.invalide", [{ champ: "libelles", code: "referentiel.libelles.francais-requis" }]));
  });

  it("envoie la version lue en If-Match lors d'un remplacement (EF-03)", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(204));

    // Act
    await new ClientHttpFetch(SESSION, () => "fr-CA", transport).remplacer("/api/v1/x", {}, 7);

    // Assert
    expect(transport).toHaveBeenCalledWith("/api/v1/x", expect.objectContaining({
      headers: { "If-Match": "\"7\"", Authorization: "Bearer jeton-abc", "Accept-Language": "fr-CA", "Content-Type": "application/json" },
    }));
  });

  it("envoie la version lue en If-Match lors d'une action sur une ressource versionnée (VM-10)", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(204));

    // Act
    await new ClientHttpFetch(SESSION, () => "fr-CA", transport).envoyer("/api/v1/x/vue", {}, 3);

    // Assert
    expect(transport).toHaveBeenCalledWith("/api/v1/x/vue", expect.objectContaining({ method: "POST",
      headers: { "If-Match": "\"3\"", Authorization: "Bearer jeton-abc", "Accept-Language": "fr-CA", "Content-Type": "application/json" },
    }));
  });

  it("convertit un 409 d'édition concurrente en conflit nommant l'auteur et l'instant (EF-03)", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(409, {
      code: "commun.conflit.modification-concurrente", auteur: "Dre Alice Tremblay", modifieLe: "2026-11-27T14:03:00Z",
    }));

    // Act & Assert
    await expect(new ClientHttpFetch(SESSION, () => "fr-CA", transport).remplacer("/api/v1/x", {}, 0)).rejects.toEqual(
      new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Dre Alice Tremblay", modifieLe: "2026-11-27T14:03:00Z" }));
  });

  it("ne voit aucun conflit dans un 409 sans auteur", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(409, { code: "referentiel.catalogue.code-deja-utilise" }));

    // Act & Assert
    await expect(new ClientHttpFetch(SESSION, () => "fr-CA", transport).lire("/api/v1/x")).rejects.toMatchObject({ conflit: null });
  });

  it("donne un code générique à une erreur sans corps lisible", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(new Response("pas du json", { status: 502 }));

    // Act & Assert
    await expect(new ClientHttpFetch(SESSION, () => "fr-CA", transport).lire("/api/v1/x")).rejects.toMatchObject({
      statut: 502, code: "commun.erreur-interne", erreurs: [],
    });
  });

  it("appelle le transport sans le lier au client, comme l'exige le fetch du navigateur", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(200, { ok: true }));

    // Act
    await new ClientHttpFetch(SESSION, () => "fr-CA", transport).lire("/api/v1/x");

    // Assert
    expect(transport.mock.contexts[0]).toBeUndefined();
  });

  it("télécharge un fichier nommé par la forme encodée de Content-Disposition", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(new Response("a;b", { status: 200,
      headers: { "Content-Disposition": "attachment; filename=\"cas.csv\"; filename*=UTF-8''cas%20mars.csv" } }));

    // Act
    const fichier = await new ClientHttpFetch(SESSION, () => "fr-CA", transport).telecharger("/api/v1/x");

    // Assert
    expect(fichier.nom).toBe("cas mars.csv");
    expect(await fichier.contenu.text()).toBe("a;b");
    expect(transport).toHaveBeenCalledWith("/api/v1/x", expect.objectContaining({ method: "GET" }));
  });

  it("demande un fichier par POST avec son corps", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(new Response("x", { status: 200,
      headers: { "Content-Disposition": "attachment; filename=\"cas.xlsx\"" } }));

    // Act
    const fichier = await new ClientHttpFetch(SESSION, () => "fr-CA", transport).telecharger("/api/v1/x", { format: "xlsx" });

    // Assert
    expect(fichier.nom).toBe("cas.xlsx");
    expect(transport).toHaveBeenCalledWith("/api/v1/x", expect.objectContaining({ method: "POST", body: "{\"format\":\"xlsx\"}" }));
  });

  it("nomme « export » un fichier sans Content-Disposition", () => {
    // Act
    const noms = [nomDuFichier(null), nomDuFichier("attachment")];

    // Assert
    expect(noms).toEqual(["export", "export"]);
  });

  it("convertit le refus d'un téléchargement en ErreurApi", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(reponse(400, { code: "commun.validation.invalide",
      erreurs: [{ champ: "libelles", code: "referentiel.libelles.francais-requis" }] }));

    // Act & Assert
    await expect(new ClientHttpFetch(SESSION, () => "fr-CA", transport).telecharger("/api/v1/x", {})).rejects.toEqual(
      new ErreurApi(400, "commun.validation.invalide", [{ champ: "libelles", code: "referentiel.libelles.francais-requis" }]));
  });
});
