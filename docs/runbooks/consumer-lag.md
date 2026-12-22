# Kafka consumer falling behind

**Impact:** new cases are found by text but not by meaning yet, or ticket triage in batch is late. Nothing is lost.

## Confirm

1. Was there an import or `POST /admin/reindex`? Then lag is expected. Check that it goes down.
2. List the groups:

   ```bash
   $DC exec kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:19092 --describe --all-groups
   ```

3. `CONSUMER-ID` empty means that nobody is consuming. Lag growing in only one partition means one stuck message.

## Common causes

| Sign | Cause | Fix |
|---|---|---|
| No consumer | worker stopped | `$DC up -d knowledge-worker` and read its logs |
| Lag goes down slowly | the embedding model is the limit | wait, or run Ollama with a GPU. More consumers do not help |
| Retries in the log | Ollama or database failing | fix the dependency; the messages go on by themselves |
| Consumer joins and leaves all the time | one message takes longer than `max.poll.interval.ms` | find the message in the trace, raise the interval |

## Over when

Lag reaches zero. Check for [dead letters](dead-letters.md) created meanwhile.
