# Evaluation

Datasets and reports are versioned. The data they need is public and downloaded by `tools/github-importer` into `data/` (not versioned).

| Dataset | What it measures | Items |
|---|---|---|
| `search-v1.jsonl` | Finding the right case from a paraphrased question | 40 questions, half in Portuguese, one expected case each |

The questions were written from the issue title and description only, before running any search, by an AI assistant playing a support analyst. They avoid copying the title, except for a few that carry the exact error message, as real tickets do.

## Reproduce

```bash
./mvnw -q package -DskipTests
export CASEBASE_API_KEY=... GITHUB_TOKEN=...
IMPORTER="java -jar tools/github-importer/target/github-importer-0.0.1-SNAPSHOT.jar"
$IMPORTER fetch --repo=keycloak/keycloak --stack=java --max=600 --out=data/cases/keycloak.jsonl
$IMPORTER load --in=data/cases/keycloak.jsonl
java -jar tools/eval-runner/target/eval-runner-0.0.1-SNAPSHOT.jar search \
  --dataset=eval/datasets/search-v1.jsonl --out=eval/reports/search-v1
```
