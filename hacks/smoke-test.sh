#!/bin/bash
# Checks a running demo: registers a public example case, waits for the index, searches it and triages a ticket.
set -euo pipefail
KNOWLEDGE_URL=${KNOWLEDGE_URL:-http://localhost:8080}
TRIAGE_URL=${TRIAGE_URL:-http://localhost:8082}
UI_URL=${UI_URL:-http://localhost:8088}
call() { curl -sS --fail-with-body -H "X-API-Key: ${CASEBASE_API_KEY:-change-me}" "$@"; }

for url in "$KNOWLEDGE_URL" "$TRIAGE_URL"; do
  curl -sf --retry 120 --retry-delay 5 --retry-all-errors -o /dev/null "$url/actuator/health"
done

id=$(call -H 'Content-Type: application/json' "$KNOWLEDGE_URL/cases" -d '{
  "externalRef": "demo/shop#1", "title": "Invoice export fails when the customer has no address", "stack": ["JAVA"],
  "symptom": "Exporting invoices to PDF returns HTTP 500 for some customers.",
  "rootCause": "InvoiceExporter reads customer.address.city without checking for null.",
  "solution": "Print an empty address block when the customer has no address.",
  "filesChanged": ["src/main/java/demo/shop/InvoiceExporter.java"]}' | jq -r .id)
echo "case $id registered"

for _ in $(seq 120); do
  status=$(call "$KNOWLEDGE_URL/cases/$id" | jq -r .status)
  [ "$status" = INDEXED ] && break
  sleep 5
done
[ "$status" = INDEXED ] || { echo "the case was not indexed: $status"; exit 1; }
echo "case indexed"

call -G "$KNOWLEDGE_URL/cases/search" --data-urlencode "q=erro ao gerar nota de cliente sem endereço" \
  | jq -e '.[0] | {externalRef, title, score}'

call --max-time 600 -H 'Content-Type: application/json' "$TRIAGE_URL/triages" \
  -d '{"description": "The invoice PDF fails with error 500 when I export it for a customer without an address"}' \
  | jq -e 'select(.similarCases | length > 0) | {stack, probableCause, suspectFiles, degraded, latencyMs}'

curl -sSf "$UI_URL/evaluation" | grep -q app-root
call -G "$UI_URL/api/knowledge/cases/search" --data-urlencode "q=invoice" | jq -e 'length > 0' > /dev/null
call "$UI_URL/api/triage/triages" | jq -e '.content | length > 0' > /dev/null
echo "UI answers and reaches both services"
