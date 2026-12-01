# inexogy-proxy

[![Maven and Docker build](https://github.com/IAmKonni/inexogy-proxy/actions/workflows/maven_and_docker.yml/badge.svg)](https://github.com/IAmKonni/inexogy-proxy/actions/workflows/maven_and_docker.yml)

This project is a Quarkus-based proxy for the `/last_reading` endpoint of the [inexogy API](https://api.inexogy.com/docs/) (formerly Discovergy). The proxy handles the OAuth 1.0a authorization and exposes the data on an endpoint without authorization, which is easier to integrate into tools and platforms such as Node-RED or Home Assistant.

## Migrating from discovergy-proxy

This project was previously called `discovergy-proxy` (Discovergy has been renamed to inexogy).

* The Docker image is now `iamkonni/inexogy-proxy`. The old image `iamkonni/discovergy-proxy` no longer receives updates, so change the `image:` line in your compose file.
* The environment variables are now called `INEXOGY_*`. The old names (`DISCOVERGY_EMAIL`, `DISCOVERGY_PASSWORD`, `DISCOVERGY_CLIENTID`, `DISCOVERGY_BASE_URL`, … as well as `discovergy.*`) still work as a fallback, so existing setups keep running without changes.
* The old GitHub URL redirects to this repository.

## Installation / Setup

The image is available for `linux/amd64` and `linux/arm64` (e.g. Raspberry Pi 4/5 with a 64-bit OS) from two registries:

* Docker Hub: `iamkonni/inexogy-proxy`
* GitHub Container Registry: `ghcr.io/iamkonni/inexogy-proxy`

Image tags:

| Tag | Description |
|---|---|
| `latest` | Current state of the `master` branch |
| `2.1.0`, `2.1`, `2` | Released versions (`x.y.z` is fixed, `x.y` and `x` move to the newest matching release) |
| `<commit sha>` | A specific commit |

The REST endpoint is exposed on port 8080.

Example docker-compose file. Replace the environment variables with your personal inexogy credentials.

```docker-compose.yml
services:
  inexogy-proxy:
    image: iamkonni/inexogy-proxy:latest
    container_name: inexogy-proxy
    environment:
      - TZ=Europe/Berlin
      - INEXOGY_EMAIL=***your_mail_address***
      - INEXOGY_PASSWORD=***your_password***
      - INEXOGY_CLIENTID=***a_client_name_you_choose***
    restart: unless-stopped
    ports:
      - "8080:8080"
```

Optional environment variables:

| Variable | Default | Description |
|---|---|---|
| `INEXOGY_BASE_URL` | `https://api.inexogy.com/public/v1` | Base URL of the API |
| `INEXOGY_TIMEOUT` | `PT15S` | Timeout for API requests (ISO-8601 duration) |
| `INEXOGY_TOKEN_LIFETIME` | `PT24H` | After this time the OAuth tokens are renewed proactively |
| `QUARKUS_LOG_CATEGORY__ROCKS_KONRATH__LEVEL` | `INFO` | Set to `DEBUG` to log incoming requests |

Health and metrics endpoints: `/q/health`, `/q/health/live`, `/q/health/ready`, `/q/metrics`.

## Requesting the data

Just use HTTP GET requests to the following endpoint:

```endpoint
http(s)://host:8080/last_reading/<meterId>
```

The response of the API is passed through unchanged and looks like:

```application/json
{
  "time": 1643927694108,
  "values": {
    "energyOut": 126890677000000,
    "energy2": 0,
    "energy1": 70041149000000,
    "energyOut1": 126890677000000,
    "power": 564100,
    "energyOut2": 0,
    "power3": 200600,
    "power1": 173200,
    "energy": 70041149000000,
    "power2": 190300
  }
}
```

Error handling:

* invalid meter id → `400`
* client errors of the API (e.g. unknown meter `404`, rate limit `429`) are passed through
* API not reachable or server error → `502`

If the API rejects the tokens (`401`/`403`), the proxy logs in again automatically and retries once.

## Building

Requirements: Java 21 and Docker. Maven is provided via the wrapper.

```shell
# run tests and build the JVM application
./mvnw verify

# build the native executable inside a container (no local GraalVM needed)
./mvnw package -Dnative -Dquarkus.native.container-build=true
docker build -f src/main/docker/Dockerfile.native-distroless -t inexogy-proxy .
```

The GitHub Action runs the tests on every push and pull request. It builds the native
executable on an amd64 and an arm64 runner and combines both into one multi-arch image
(`src/main/docker/Dockerfile.native-multiarch`).

Publishing (not on pull requests):

* push to `master` → tags `latest` and the commit SHA
* published GitHub release with a SemVer tag (e.g. `v2.1.0`) → tags `2.1.0`, `2.1`, `2` and the commit SHA

The image is pushed to Docker Hub and to the GitHub Container Registry. Docker Hub needs
the repository secrets `DOCKER_USER` and `DOCKER_PASSWORD` (a Docker Hub access token);
GHCR uses the built-in `GITHUB_TOKEN`.

Release workflow: bump `<version>` in `pom.xml`, merge to `master`, then create a GitHub
release with the tag `v<version>`.
