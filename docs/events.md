# Event and inventory corrections

Create movements with `POST /api/events/atomic`. The event and all its items
are committed together, or rolled back together if any item fails. Provide a
new UUID as `operationKey` for each operation. If a request times out, retry
with the same key and identical body; changing the body requires a new key.

Example: increase an existing item's quantity by 2.

```json
{
  "operationKey": "9ef64fd9-4770-4734-a33e-63aa2ffdeaea",
  "role": "AJUSTE_POSITIVO",
  "eventDate": "2026-12-22T20:00:00",
  "description": "Inventory correction",
  "items": [
    {
      "itemId": 1,
      "name": "Tomate",
      "quantity": 2,
      "changeLocation": false
    }
  ]
}
```

For a decrease use `AJUSTE_NEGATIVO` with a positive quantity. The item's name
must match its current name. To change location, use `CAMBIO_UBICACION`, set
`quantity` to zero, `changeLocation` to true and `locationId` to the new
location ID (or null to clear it).
New location changes record the IDs and names before and after the movement.
Earlier events do not have these snapshots and cannot be reconstructed from them.

Recorded events and event items cannot be modified or deleted. Correct them by
creating a new event instead. Direct changes to an item's quantities or
location return HTTP 409, as do changes to its product or batch. Items and
batches with active stock cannot be deactivated until stock-removal events
reduce it to zero. The legacy `POST /api/events` and
`POST /api/event-items` endpoints also return 409; use the atomic endpoint.
Locations referenced by any item, including inactive items, cannot be deleted.
