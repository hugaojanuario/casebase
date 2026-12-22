# Dead letter

**Impact:** one case, repository or ticket was not processed, and will not be until someone acts.

## Confirm

Read the message and the error, which Spring Kafka saves in the headers:

```bash
$DC exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:19092 \
  --topic casebase.case.registered.v1.dlq --from-beginning --property print.headers=true --timeout-ms 5000
```

## Decide

| `kafka_dlt-exception-message` | Meaning | Action |
|---|---|---|
| connection refused, timeout | a dependency was down | make sure it is back, then reprocess |
| `Invalid event`, `Unexpected event` | the producer sent something wrong | do not reprocess; fix the producer |
| anything else | defect in the consumer | fix, deploy, then reprocess |

## Reprocess

```bash
curl -X POST -H "X-API-Key: $CASEBASE_API_KEY" http://localhost:8080/admin/dlq/case.registered/reprocess
```

It only sends back what was in the topic when the call started. Repeating is safe: consumers ignore events already processed.

## Over when

The case is `INDEXED`, and no new message arrives in the DLQ.
