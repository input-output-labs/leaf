# REST API – Conventions et règles de conception

Version du document : 1.0

## 1. Objectifs

Ce document définit les conventions générales à respecter lors de la conception, du développement et de la maintenance des API REST.

L’objectif est de garantir :

- Une structure homogène sur l’ensemble des endpoints.
- Une utilisation cohérente des méthodes HTTP.
- Une gestion normalisée des réponses et des erreurs.
- Un format de données prévisible pour les consommateurs de l’API.
- Une pagination et un filtrage uniformisés.
- Une facilité de maintenance et d’évolution.

Ces conventions sont applicables à tous les endpoints de l’API, indépendamment de leur domaine fonctionnel.

Les agents IA intervenant sur le code doivent considérer ce document comme une référence normative.

### 1.1. Principes fondamentaux

1. Respecter les conventions HTTP et REST.
2. Ne pas réinventer des mécanismes déjà fournis par HTTP.
3. Ne pas introduire de conventions spécifiques à un endpoint lorsqu’une convention globale existe.
4. Privilégier la simplicité et la prévisibilité.
5. Ne pas introduire de rupture de compatibilité sans justification.
6. Centraliser les mécanismes communs plutôt que les réimplémenter dans chaque contrôleur.

## 2. Format général

### 2.1. Format des données

Toutes les données échangées doivent utiliser le format JSON.

| Propriété | Règle |
| --- | --- |
| Format | JSON |
| Encodage | UTF-8 |
| Content-Type des requêtes JSON | `application/json` |
| Content-Type des réponses JSON | `application/json` |
| Nommage des propriétés | camelCase |
| Dates | ISO 8601 |
| Fuseau horaire | UTC |
| Identifiants | Format String |

Les dates doivent être exprimées au format ISO 8601 avec indication du fuseau horaire.

Exemple :

```json
{
  "createdAt": "2026-12-17T10:30:00Z",
  "updatedAt": "2026-12-17T11:45:00Z"
}
```

## 3. Codes de réponse HTTP

L’API doit utiliser les codes HTTP standards pour indiquer le résultat des opérations.

Il ne faut pas utiliser systématiquement HTTP 200 pour toutes les réponses.

### 3.1. Réponses positives

| Code | Nom | Utilisation |
| --- | --- | --- |
| 200 | OK | Lecture ou modification réussie avec contenu |
| 201 | Created | Création réussie d’une ressource |
| 202 | Accepted | Opération acceptée pour traitement asynchrone |
| 204 | No Content | Opération réussie sans contenu de réponse |

Règles :

- **GET** : retourner HTTP 200 avec la ressource demandée.
- **POST** : lorsqu’une ressource est créée, retourner HTTP 201. Si possible, ajouter le header `Location` indiquant l’URL de la ressource créée.
- **PUT / PATCH** : retourner HTTP 200 avec la ressource modifiée. HTTP 204 est également possible si aucun contenu n’est retourné.
- **DELETE** : retourner HTTP 204 lorsque la suppression est effectuée sans retour de contenu.
- **Traitement asynchrone** : retourner HTTP 202 lorsque l’opération a été acceptée mais que son exécution n’est pas terminée. Ne pas utiliser HTTP 200 pour signaler qu’une opération asynchrone est terminée si elle ne l’est pas.

Exemple :

```http
HTTP/1.1 201 Created
Location: /resources/123
```

### 3.2. Réponses négatives

| Code | Nom | Utilisation |
| --- | --- | --- |
| 400 | Bad Request | Requête mal formée ou paramètres invalides |
| 401 | Unauthorized | Authentification absente ou invalide |
| 403 | Forbidden | Accès interdit |
| 404 | Not Found | Ressource inexistante |
| 405 | Method Not Allowed | Méthode HTTP non supportée |
| 406 | Not Acceptable | Format de réponse non supporté |
| 409 | Conflict | Conflit avec l’état actuel de la ressource |
| 413 | Content Too Large | Contenu de requête trop volumineux |
| 415 | Unsupported Media Type | Type de contenu non supporté |
| 422 | Unprocessable Content | Données syntaxiquement valides mais invalides |
| 429 | Too Many Requests | Limite de requêtes dépassée |
| 500 | Internal Server Error | Erreur interne |
| 503 | Service Unavailable | Service temporairement indisponible |

Règles importantes :

- Ne jamais retourner HTTP 200 lorsqu’une opération a échoué.
- Ne pas utiliser HTTP 500 pour une erreur métier prévisible.
- Utiliser HTTP 409 pour les conflits liés à l’état d’une ressource.
- Utiliser HTTP 422 pour les erreurs de validation des données.
- Utiliser HTTP 404 lorsqu’une ressource demandée n’existe pas.

Le choix entre HTTP 400 et HTTP 422 doit être cohérent dans toute l’API.

Convention retenue :

- **400** : problème de structure de la requête ou de paramètres.
- **422** : problème de validation du contenu transmis.

## 4. Format des réponses

### 4.1. Réponse contenant une ressource unique

Lorsqu’un endpoint retourne une ressource unique, celle-ci doit être retournée directement.

Ne pas ajouter d’enveloppe générique contenant `success`, `data` ou `message`.

Format attendu :

```json
{
  "id": "123",
  "name": "My resource",
  "enabled": true,
  "createdAt": "2026-12-17T10:30:00Z"
}
```

Format à éviter :

```json
{
  "success": true,
  "message": "Operation successful",
  "data": {
    "id": "123",
    "name": "My resource"
  }
}
```

Justification : le code HTTP indique déjà si l’opération a réussi ou échoué. L’objet JSON doit être consacré aux données de la ressource.

### 4.2. Réponse contenant une collection

Toutes les réponses contenant une collection doivent utiliser une structure commune.

Format obligatoire :

```json
{
  "items": [
    { "id": "123", "name": "Resource A" },
    { "id": "456", "name": "Resource B" }
  ],
  "pagination": {
    "total": 125,
    "limit": 20,
    "offset": 0,
    "hasMore": true
  }
}
```

Règles :

- La propriété `items` contient toujours un tableau.
- La propriété `pagination` contient les informations de pagination.
- La structure doit être identique sur tous les endpoints retournant des collections.
- Les collections vides doivent retourner un tableau vide.
- Une collection vide ne constitue pas une erreur.
- Ne pas retourner `null` à la place d’un tableau vide.

Exemple de collection vide :

```json
{
  "items": [],
  "pagination": {
    "total": 0,
    "limit": 20,
    "offset": 0,
    "hasMore": false
  }
}
```

### 4.3. Métadonnées complémentaires

Si des métadonnées complémentaires sont nécessaires, elles peuvent être ajoutées dans une propriété `metadata`.

Ne pas ajouter de métadonnées inutiles.

## 5. Format des erreurs

### 5.1. Standard utilisé

Toutes les erreurs doivent respecter le standard RFC 9457 : Problem Details for HTTP APIs.

Le Content-Type doit être `application/problem+json`.

L’objectif est de disposer d’un format d’erreur unique, quel que soit l’endpoint concerné.

### 5.2. Structure générale

```json
{
  "type": "https://api.example.com/problems/validation-error",
  "title": "Validation failed",
  "status": 422,
  "detail": "The provided resource contains invalid fields.",
  "instance": "/resources",
  "code": "VALIDATION_ERROR",
  "errors": [
    {
      "field": "name",
      "code": "REQUIRED",
      "message": "Name is required."
    }
  ]
}
```

| Propriété | Obligatoire | Description |
| --- | --- | --- |
| type | Oui | URI identifiant le type de problème |
| title | Oui | Description courte du problème |
| status | Oui | Code HTTP |
| detail | Recommandé | Description détaillée |
| instance | Recommandé | URI de la requête concernée |
| code | Oui (extension API) | Code d’erreur stable et exploitable |
| errors | Non | Liste des erreurs détaillées |

Les propriétés `code` et `errors` sont des extensions propres à notre API.

### 5.3. Codes d’erreur

Chaque catégorie d’erreur doit disposer d’un code stable.

| Code | Description |
| --- | --- |
| VALIDATION_ERROR | Erreur de validation |
| RESOURCE_NOT_FOUND | Ressource inexistante |
| RESOURCE_ALREADY_EXISTS | Ressource déjà existante |
| INVALID_STATE_TRANSITION | Transition d’état impossible |
| INSUFFICIENT_PERMISSIONS | Permissions insuffisantes |
| INVALID_REQUEST | Requête invalide |
| INTERNAL_ERROR | Erreur interne |
| OPERATION_NOT_ALLOWED | Opération interdite |

Les codes d’erreur doivent être indépendants des messages textuels.

Un client doit pouvoir identifier une erreur à partir de son code sans analyser son message.

Les codes existants ne doivent pas être renommés arbitrairement.

### 5.4. Erreurs de validation

Lorsqu’une requête contient plusieurs erreurs de validation, toutes les erreurs doivent être retournées dans la propriété `errors`.

Règles :

- `field` identifie la propriété concernée.
- `code` identifie précisément l’erreur.
- `message` fournit une explication compréhensible.
- Plusieurs erreurs peuvent concerner une même requête.
- Les erreurs doivent être aussi précises que possible.

### 5.5. Erreurs métier

Les erreurs métier doivent être distinguées des erreurs techniques.

Une erreur métier prévisible ne doit pas provoquer une réponse HTTP 500.

Exemple :

```json
{
  "type": "https://api.example.com/problems/invalid-state",
  "title": "Invalid resource state",
  "status": 409,
  "detail": "The resource cannot be activated in its current state.",
  "instance": "/resources/123/activate",
  "code": "INVALID_STATE_TRANSITION"
}
```

### 5.6. Erreurs internes

Les erreurs internes doivent être interceptées et transformées en réponses normalisées.

Ne jamais exposer au client :

- Stack traces.
- Messages d’exception techniques.
- Requêtes SQL.
- Requêtes MongoDB.
- Chemins de fichiers internes.
- Informations sur l’infrastructure.
- Informations sensibles de configuration.

Les détails techniques doivent rester dans les logs serveur.

## 6. Méthodes HTTP et opérations

Les méthodes HTTP doivent respecter leur sémantique.

| Méthode | Utilisation | Idempotente |
| --- | --- | --- |
| GET | Lecture | Oui |
| POST | Création ou action | Non par défaut |
| PUT | Remplacement complet | Oui |
| PATCH | Modification partielle | Selon l’implémentation |
| DELETE | Suppression | Oui |

### 6.1. GET

Utilisé pour récupérer une ressource ou une collection.

Un GET ne doit jamais modifier l’état métier d’une ressource.

### 6.2. POST

Utilisé pour créer une nouvelle ressource. Retour attendu : HTTP 201.

POST peut également être utilisé pour déclencher une action métier.

### 6.3. PUT

Utilisé pour remplacer intégralement une ressource.

Le corps doit représenter l’ensemble des propriétés modifiables de la ressource.

Les champs absents ne doivent pas être silencieusement interprétés comme des modifications partielles.

### 6.4. PATCH

Utilisé pour modifier partiellement une ressource.

Seules les propriétés explicitement transmises doivent être modifiées.

La convention de PATCH doit préciser la gestion de `null` :

- Propriété absente : ne pas modifier.
- Propriété présente avec une valeur : modifier.
- Propriété présente avec `null` : appliquer la règle de nullabilité définie pour la propriété.

Le format de PATCH doit être documenté. Si nécessaire, utiliser un standard comme JSON Merge Patch.

### 6.5. DELETE

Utilisé pour supprimer une ressource.

Retour attendu : `204 No Content`.

Une suppression répétée doit avoir un comportement documenté et cohérent.

## 7. Organisation des endpoints

### 7.1. Nommage

Les endpoints doivent représenter des ressources et utiliser des noms plutôt que des verbes.

Utiliser le pluriel pour les collections.

Les noms doivent être explicites et cohérents.

À éviter : `GET /getResources`, `POST /createResource`, `POST /deleteResource`.

### 7.2. Relations entre ressources

Les ressources peuvent être accessibles par leurs relations.

Exemple :

```http
GET /organizations/{organizationId}/resources
GET /organizations/{organizationId}/resources/{resourceId}
```

La profondeur d’imbrication doit rester raisonnable.

### 7.3. Actions métier

Certaines opérations ne correspondent pas directement à un CRUD.

Dans ce cas, une action peut être représentée par un endpoint dédié.

Exemples : `POST /resources/{id}/activate`, `POST /orders/{id}/cancel`.

Règles :

- Utiliser POST pour déclencher une action métier.
- Utiliser un nom explicite pour l’action.
- Ne pas transformer systématiquement les opérations CRUD en actions.
- Retourner un code HTTP cohérent avec le résultat de l’opération.
- Retourner HTTP 202 si l’action est acceptée mais exécutée de manière asynchrone.

## 8. Pagination

Tous les endpoints retournant potentiellement une collection doivent supporter la pagination.

Aucun endpoint ne doit retourner une collection de taille illimitée.

### 8.1. Pagination standard

| Paramètre | Description |
| --- | --- |
| limit | Nombre maximum d’éléments retournés |
| offset | Position de départ |

Exemple : `GET /resources?limit=20&offset=40` retourne les éléments 41 à 60.

### 8.2. Valeurs par défaut

| Paramètre | Valeur |
| --- | --- |
| limit | 20 |
| offset | 0 |
| limit maximum | 500 |

Règles :

- Si `limit` est absent, utiliser 20.
- Si `offset` est absent, utiliser 0.
- `offset` ne peut pas être négatif.
- `limit` doit être strictement positif.
- `limit` ne peut pas dépasser 500.
- Les valeurs invalides doivent produire une réponse HTTP 400.

La limite maximale peut être adaptée pour certains endpoints avec justification.

### 8.3. Métadonnées de pagination

Chaque collection paginée doit retourner `items` et `pagination` (`total`, `limit`, `offset`, `hasMore`).

`total` doit correspondre au nombre total d’éléments correspondant aux filtres, indépendamment de la pagination.

### 8.4. Tri

| Paramètre | Description |
| --- | --- |
| sort | Champ utilisé pour le tri |
| order | Sens du tri : `asc` ou `desc` |

Règles :

- Le tri par défaut doit être documenté.
- Le sens par défaut doit être documenté.
- Les champs de tri autorisés doivent être explicitement définis.
- Ne jamais injecter directement un nom de propriété transmis par le client dans une requête de base de données.
- Le tri doit être déterministe. Pour cela, ajouter un critère secondaire unique, par exemple l’identifiant de la ressource.

### 8.5. Filtrage

Les collections peuvent proposer des filtres à travers des paramètres URL.

Règles :

- Les filtres doivent utiliser des noms explicites.
- Les filtres doivent être documentés.
- Les valeurs invalides doivent être rejetées.
- Les filtres doivent être combinables.
- Les filtres ne doivent pas permettre de contourner les règles métier.

## 9. Architecture technique recommandée

Les mécanismes transversaux doivent être centralisés.

Il faut éviter que chaque contrôleur implémente individuellement les conventions de réponse et de gestion des erreurs.

| Composant | Responsabilité |
| --- | --- |
| GlobalExceptionHandler | Transformation des exceptions en erreurs HTTP normalisées |
| ProblemDetailsFactory | Construction des réponses d’erreur |
| PaginationRequest | Gestion des paramètres de pagination |
| PaginationResponse | Structure commune des collections |
| ValidationConfiguration | Gestion homogène des erreurs de validation |

Ces composants sont des exemples d’organisation, pas des classes obligatoires.

L’implémentation doit rester cohérente avec l’architecture existante du projet.

## 10. Checklist d’audit pour les agents IA

Lorsqu’un agent IA intervient sur une API existante, il doit vérifier les points suivants.

### 10.1. Codes HTTP

- Les GET réussis retournent HTTP 200.
- Les créations retournent HTTP 201.
- Les traitements asynchrones retournent HTTP 202.
- Les suppressions sans contenu retournent HTTP 204.
- Les erreurs retournent un code HTTP approprié.
- Les erreurs métier ne retournent pas HTTP 500.
- HTTP 200 n’est jamais utilisé pour masquer une erreur.

### 10.2. Formats des réponses

- Les ressources uniques sont retournées directement.
- Les réponses ne contiennent pas d’enveloppe `success` / `data` inutile.
- Les collections utilisent systématiquement `items`.
- Les collections utilisent systématiquement `pagination`.
- Les collections vides retournent `items: []`.
- Les propriétés respectent le camelCase.
- Les dates respectent ISO 8601.

### 10.3. Gestion des erreurs

- Toutes les erreurs respectent RFC 9457.
- Le Content-Type est `application/problem+json`.
- Les propriétés obligatoires sont présentes.
- Chaque erreur possède un code stable.
- Les erreurs de validation sont détaillées dans `errors`.
- Les erreurs métier sont correctement identifiées.
- Les exceptions techniques sont interceptées.
- Aucune information technique sensible n’est exposée.

### 10.4. Méthodes HTTP

- GET ne modifie jamais l’état métier.
- POST est utilisé pour les créations et les actions métier.
- PUT représente un remplacement complet.
- PATCH représente une modification partielle.
- DELETE est utilisé pour les suppressions.
- Les actions métier utilisent des endpoints explicites.

### 10.5. Pagination et filtrage

- Toutes les collections potentiellement volumineuses sont paginées.
- La pagination utilise une structure commune.
- La limite par défaut est 20.
- La limite maximale est 500.
- Les valeurs négatives sont rejetées.
- Le total correspond aux filtres appliqués.
- Le tri est déterministe.
- Les champs de tri sont contrôlés.
- Les filtres sont documentés.

## 11. Instructions spécifiques aux agents IA

Lorsqu’un agent IA reçoit une tâche concernant une API REST existante, il doit appliquer les instructions suivantes.

### Avant toute modification

1. Analyser les endpoints concernés.
2. Identifier les conventions déjà utilisées.
3. Comparer leur fonctionnement avec ce document.
4. Identifier les écarts.
5. Vérifier si une implémentation commune existe déjà.

### Pendant les modifications

1. Réutiliser les mécanismes transversaux existants.
2. Éviter les implémentations spécifiques lorsqu’une solution globale existe.
3. Ne pas introduire de nouvelles conventions.
4. Préserver la compatibilité des endpoints existants.
5. Ne pas modifier le comportement métier sans nécessité.
6. Ajouter ou adapter les tests automatisés.

### Après les modifications

L’agent doit fournir un compte rendu comprenant :

- Les endpoints analysés.
- Les règles respectées.
- Les écarts identifiés.
- Les corrections réalisées.
- Les éventuels écarts non corrigés et leur justification.
- Les tests réalisés et leur résultat.

### Règle fondamentale

Une règle de ce document ne doit pas être considérée comme respectée simplement parce qu’une implémentation semble similaire.

L’agent doit vérifier le comportement réel du code, notamment les codes HTTP retournés, les structures JSON et les cas d’erreur.

En cas d’impossibilité de vérifier une règle, l’agent doit le signaler plutôt que de supposer qu’elle est respectée.

Fin du document – REST API Conventions v1.0
