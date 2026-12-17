# Gestion de flotte de véhicules - COGIP

TP Java (POO et Hibernate/JPA) avec PostgreSQL sous Docker. L'objectif est de suivre les kilométrages des véhicules et l'historique des emprunts en ligne de commande.

## Outils utilisés

* Java 17 et Maven
* Hibernate ORM 6.6.59.Final
* PostgreSQL 16 (Docker Compose)

## Lancer le projet

Démarrer la base :
```bash
docker compose up -d --wait
```

Créer les tables :
```bash
docker compose exec -T db psql -v ON_ERROR_STOP=1 -1 -U cogip -d flotte < schema.sql
```

Lancer le programme :
```bash
mvn compile exec:java -Dexec.mainClass="fr.cogip.flotte.Main"
```

Arrêter la base :
```bash
docker compose down
```

## Résultats des tests

### État du parc

| Code de parc | Type | Compteur | Marge | Décision |
| :--- | :--- | :--- | :--- | :--- |
| `CG-101-AA` | `VoitureThermique` | `45000` | `0` | `CONVOQUER` |
| `CG-202-BB` | `VoitureElectrique` | `59960` | `40` | `OK` |
| `CG-303-CC` | `UtilitaireThermique` | `10000` | `15000` | `OK` |
| `TR-004` | `TrottinetteElectrique` | `2004` | `-4` | `CONVOQUER` |

### Contrôle des relevés

* Côté Java (`CG-101-AA`, 44 999 km le 4 mars) : refusé par une `IllegalArgumentException` car le kilométrage baisse.
* Côté SQL (deuxième relevé le 3 mars pour `CG-101-AA`) : refusé par la contrainte unique de PostgreSQL :

```text
ERROR: duplicate key value violates unique constraint "releve_vehicule_id_jour_key"
DETAIL: Key (vehicule_id, jour)=(1, 2026-03-03) already exists.
```

### Recharge

* `CG-202-BB` : `RECHARGE CONSEILLEE` à 20 %, `BATTERIE OK` à 21 %.
* `TR-004` : `RECHARGE CONSEILLEE` à 20 %, `BATTERIE OK` à 21 %.

### Requête SQL de contrôle (Q9)

```text
 code_parc | nb_releves | compteur_courant 
-----------+------------+------------------
 CG-101-AA |          2 |            45000
 CG-202-BB |          2 |            59960
 CG-303-CC |          0 |            10000
 TR-004    |          2 |             2004
(4 rows)
```

## Réponses aux questions

**Q1.**
* Employé vers véhicules : Nora Lopez (`E17`) a emprunté `CG-101-AA` et `TR-004`.
* Véhicule vers employés : `TR-004` a été empruntée par Yan Martin (`E24`) et Nora Lopez (`E17`).
* Ce qu'on perd avec des couples distincts : les dates et le nombre de prêts (les deux emprunts de `CG-101-AA` par Nora seraient confondus).

**Q2.**
* Avec `static`, la liste est partagée par tous les véhicules, donc la deuxième voiture verra le relevé ajouté sur la première.
* Si `getReleves()` renvoie la liste modifiable, on peut ajouter ou supprimer des relevés sans passer par `ajouterReleve()`, ce qui contourne les vérifications.
* Solution :
```java
public List<Releve> getReleves() {
    return Collections.unmodifiableList(releves);
}
```

**Q3.**
* `v.releves` : interdit (`private`, accessible seulement dans `Vehicule`).
* `v.intervalleRevision()` : interdit (`protected`, accessible seulement dans le même paquet ou en héritage).
* `v.margeAvantRevision()` : autorisé (`public`).

**Q4.**
* Valeur affichée : `-4` ($2\,000 - 2\,004 = -4$).
* Type connu du compilateur : `Vehicule`.
* Méthode exécutée à l'exécution : celle de `TrottinetteElectrique`.

**Q5.**
* `v.rechargeConseillee(20)` ne compile pas car `v` est de type `Vehicule` et n'implémente pas `Rechargeable`.
* Sur une `List<Vehicule>`, on teste avec `instanceof` :
```java
for (Vehicule v : vehicules) {
    if (v instanceof Rechargeable r) {
        controleDepart(r, niveau);
    }
}
```
* Pour choisir la méthode de `B` :
```java
@Override
public String libelle() {
    return B.super.libelle();
}
```
* Si `A` et `B` étaient des classes, ça ne compilerait pas car Java interdit l'héritage multiple de classes.

**Q6.**
* Java ajoute `super();` par défaut.
* Ça ne compile pas car `Vehicule` a déjà un constructeur avec paramètres, donc plus de constructeur vide par défaut.
* Il suffit d'ajouter `protected Vehicule() {}` dans `Vehicule`.

**Q7.**
* Multiplicités : `Employe` (1) -- (0..*) `Emprunt` et `Vehicule` (1) -- (0..*) `Emprunt`.
* `Emprunt` permet de garder les deux prêts de Nora grâce à son `id` et à la colonne `jour`.
* Avec `@ManyToMany Set<Vehicule>`, on ne peut pas stocker de date et les doublons sont supprimés.

**Q8.**
* C'est le côté `@ManyToOne` (`Emprunt.employe` et `Emprunt.vehicule`) qui fixe les clés étrangères.
* `mappedBy` indique que la liste `@OneToMany` est juste le côté inverse.
* La transaction échoue car `employe_id` et `vehicule_id` sont à `null` (`NOT NULL` en base).

**Q9.**
```sql
SELECT v.code_parc,
       COUNT(r.id) AS nb_releves,
       COALESCE(MAX(r.km), v.km_revision) AS compteur_courant
FROM vehicule v
LEFT JOIN releve r ON r.vehicule_id = v.id
GROUP BY v.id, v.code_parc, v.km_revision
ORDER BY v.code_parc;
```
* On utilise `LEFT JOIN` pour garder `CG-303-CC` même sans relevé, `COUNT(r.id)` pour avoir `0` relevé, et `COALESCE` pour reprendre `km_revision` (`10000`).
* Les résultats sont les mêmes que ceux affichés par Java.
