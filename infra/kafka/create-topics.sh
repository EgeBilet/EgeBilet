#!/bin/bash
# docs/mimari-akis.md'deki topic'ler ve her biri için <topic>.dlt (dead-letter).
# Topic adları MSG-01 ile değişirse yalnızca bu listeyi güncelle.
set -euo pipefail

BOOTSTRAP_SERVER="${BOOTSTRAP_SERVER:-kafka:19092}"
KAFKA_TOPICS="/opt/kafka/bin/kafka-topics.sh"
PARTITIONS=3

TOPICS=(
  event.events
  ticket.commands
  ticket.events
  payment.commands
  payment.events
  order.events
)

for topic in "${TOPICS[@]}"; do
  for name in "${topic}" "${topic}.dlt"; do
    "${KAFKA_TOPICS}" --bootstrap-server "${BOOTSTRAP_SERVER}" \
      --create --if-not-exists --topic "${name}" \
      --partitions "${PARTITIONS}" --replication-factor 1
  done
done

echo "Topic'ler hazır:"
"${KAFKA_TOPICS}" --bootstrap-server "${BOOTSTRAP_SERVER}" --list
