#!/bin/bash
# Checks a running demo: registers a public example case, waits for the index, searches it and triages a ticket.
set -euo pipefail
KNOWLEDGE_URL=${KNOWLEDGE_URL:-http://127.0.0.1:8080}
TRIAGE_URL=${TRIAGE_URL:-http://127.0.0.1:8082}
UI_URL=${UI_URL:-http://127.0.0.1:8088}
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

key=$(call -H 'Content-Type: application/json' "$KNOWLEDGE_URL/access-keys" -d "{\"name\": \"smoke $(date +%s)\"}" | jq -r .key)
personal() { curl -sS --fail-with-body -H "X-API-Key: $key" "$@"; }
printf '# Batch travado\n\n## Problema\nO job noturno não termina.\n\n## Correção\nLiberar o lock.\n' \
  | personal -F "file=@-;filename=batch.md" -F "path=smoke/batch.md" "$UI_URL/api/knowledge/cases/import-notes" \
  | jq -e 'select(.registeredBy | startswith("smoke")) | {externalRef, solution, registeredBy}'
personal "$UI_URL/api/triage/status" | jq -e .chatModel
[ "$(curl -s -o /dev/null -w '%{http_code}' -X POST -H "X-API-Key: $key" "$KNOWLEDGE_URL/admin/reindex")" = 403 ]
echo "personal key works in both services and cannot administrate"

# A small public repository, read for real.
repository=${SMOKE_REPOSITORY:-https://github.com/spring-projects/spring-petclinic}
name=${repository#https://*/}
call -o /dev/null -H 'Content-Type: application/json' "$KNOWLEDGE_URL/repositories" -d "{\"url\": \"$repository\"}" || true
for _ in $(seq 180); do
  state=$(call "$KNOWLEDGE_URL/repositories?size=100" | jq -c --arg name "$name" '.content[] | select(.name == $name)')
  [[ $(jq -r .status <<< "$state") =~ READY|FAILED ]] && break
  sleep 5
done
jq -e 'select(.status == "READY" and .codeFiles > 0 and .documents > 0) | {name, codeFiles, documents}' <<< "$state" \
  || { echo "repository not read: $state"; exit 1; }

# The way Claude Code connects: MCP through the address of the UI, with a personal key.
mcp() {
  personal -D /tmp/casebase-mcp-headers -H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' \
    ${session:+-H "Mcp-Session-Id: $session"} "$UI_URL/api/$1/mcp" -d "$2"
}
connect() {
  session=
  mcp "$1" '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},
    "clientInfo":{"name":"smoke-test","version":"1"}}}' > /dev/null
  session=$(tr -d '\r' < /tmp/casebase-mcp-headers | sed -n 's/^mcp-session-id: //Ip')
  mcp "$1" '{"jsonrpc":"2.0","method":"notifications/initialized"}' > /dev/null
}
connect knowledge
mcp knowledge '{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"search_code","arguments":
  {"query":"PetController"}}}' | grep -q PetController.java
connect triage
mcp triage '{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"get_ticket_context","arguments":
  {"description":"The invoice PDF fails with error 500 when the customer has no address"}}}' | grep -q bestCases
echo "MCP answers through the UI"

curl -sSf "$UI_URL/evaluation" | grep -q app-root
# The content security policy blocks inline scripts, so the styles cannot depend on one.
page=$(curl -sSf "$UI_URL/")
grep -q 'rel="stylesheet"' <<< "$page"
if grep -Eq 'media="print"|<script>' <<< "$page"; then echo "the page needs an inline script"; exit 1; fi
call -G "$UI_URL/api/knowledge/cases/search" --data-urlencode "q=invoice" | jq -e 'length > 0' > /dev/null
call "$UI_URL/api/triage/triages" | jq -e '.content | length > 0' > /dev/null
echo "UI answers and reaches both services"
