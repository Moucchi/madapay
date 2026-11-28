# MadaPay — ETU001979 — RAFIDINJANAHARY Emmanuel
## Stack
Stack — Java 25 (Eclipse Temurin), Spring Boot 4.2.0, Gradle 9.9.2 et PostgreSQL 17 avec Docker Compose.
## Démarrage

### 1. Préparer le fichier `.env`

#### Si `.env` est absent

Sous Windows, dans PowerShell :

```powershell
Copy-Item .env.example .env 
```

Linux/MacOS :
```sh
cp .env.example .env
```
#### Génère une clé JWT à partir de 32 octets aléatoires.

Sous Windows, dans PowerShell :

```powershell
$octets = New-Object byte[] 32
$generateur = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try {
    $generateur.GetBytes($octets)
    [Convert]::ToBase64String($octets)
} finally {
    $generateur.Dispose()
}
```

Sous macOS ou Linux, avec Docker :

```sh
docker run --rm --entrypoint sh postgres:17 -c 'head -c 32 /dev/urandom | base64'
```

Copiez la valeur affichée dans `.env`, après `JWT_SECRET=`.
Définir une valeur pour `POSTGRES_PASSWORD`.

### 2. Démarrer PostgreSQL et l’API

```sh
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

### 3. Vérifier le démarrage

Ouvre `http://localhost:8080/comptes` dans ton navigateur. Une réponse
`401 Unauthorized` est attendue sans jeton JWT et confirme que l’API répond.

Pour voir les logs de démarrage ou vérifier la base avec le client
`psql` fourni par le conteneur :

```sh
docker compose logs --tail 80 api postgres
docker compose exec postgres psql -U madapay -d madapay -c "SELECT count(*) FROM comptes;"
```

### 5. Arrêter et relancer

```sh
docker compose stop
docker compose start
```
