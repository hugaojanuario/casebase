# Evaluation

Datasets and reports are versioned. The data they need is public and downloaded by `tools/github-importer` into `data/` (not versioned).

| Dataset | What it measures | Items |
|---|---|---|
| `search-v1.jsonl` | Finding the right case from a paraphrased question | 40 questions, half in Portuguese, one expected case each |
| `search-v1-corpus.txt` | Smaller base for the CI gate: the expected cases plus others of the same projects | 300 issues |
| `triage-v1.jsonl` | Stack and changed files of a new ticket | 60 issues, 15 per repository |
| `triage-v1-corpus.txt` | Issues needed by the triage evaluation: the base and the 60 tests | 1,358 issues |

The questions were written from the issue title and description only, before running any search, by an AI assistant playing a support analyst. They avoid copying the title, except for a few that carry the exact error message, as real tickets do.

The triage dataset is split by time: every test issue was solved after the last issue of the base of its repository. The code map is the exception: it shows the repositories as they are now.

## In CI

- **Search quality** runs on pull requests that touch search, prompts or this folder. It compares `search-gate-v1.json` with the current code and fails when a metric drops more than 0.05.
- **Evaluation** runs by hand (Actions > Evaluation > Run workflow): every prompt and model over the 60 issues, plus the judge. Download the artifacts and commit the reports that matter.

Runners have no GPU, so creating the vectors is slow the first time. The indexed base stays in the cache until the corpus or the indexing code changes.

## On your machine

Start the demo with `--profile apps`, then:

```bash
./mvnw -q package -DskipTests
export CASEBASE_API_KEY=change-me GITHUB_TOKEN=...
IMPORTER="java -jar tools/github-importer/target/github-importer-0.0.1-SNAPSHOT.jar"
EVAL="java -jar tools/eval-runner/target/eval-runner-0.0.1-SNAPSHOT.jar"

$IMPORTER fetch --repo=keycloak/keycloak --stack=java --max=600 --out=data/cases/keycloak.jsonl
$IMPORTER load --in=data/cases/keycloak.jsonl
$IMPORTER code-map --repo=keycloak/keycloak
$EVAL search --dataset=eval/datasets/search-v1.jsonl --out=eval/reports/search-v1
```

For triage, load only the old issues with `--solved-before` (the dates are in `.github/workflows/evaluation.yml`), then:

```bash
CASES=data/cases/keycloak.jsonl,data/cases/ng-zorro-antd.jsonl,data/cases/opensourcepos.jsonl,data/cases/glpi.jsonl
$EVAL triage --dataset=eval/datasets/triage-v1.jsonl --cases=$CASES --variant="qwen2.5:3b, prompt v1" \
  --answers=data/answers/qwen-v1.jsonl --out=eval/reports/triage-v1
$EVAL judge --answers=data/answers/qwen-v1.jsonl --cases=$CASES --variant="qwen2.5:3b, prompt v1" \
  --scores=data/scores/qwen-v1.jsonl --out=eval/reports/judge-v1
```

## Check the judge

A model gives the probable cause a score from 1 to 5, and it can be wrong. Before trusting it, open a file of `data/scores/`, read `probableCause` and `solution` in at least 20 lines and write your own score in `human`, without looking at `judge`. Then:

```bash
$EVAL agreement --scores=data/scores/qwen-v1.jsonl --out=eval/reports/judge-agreement-v1
```
