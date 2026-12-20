# Homes: engagement and account-management API additions

All endpoints below require a valid Bearer access token except the admin endpoints, which additionally require the `ADMIN` role. UUIDs are used for all resource identifiers. List endpoints use `page` (default `0`) and `size` (default `20`, maximum `100`).

## Saved properties

- `GET /api/v1/users/me/saved-properties?page=0&size=20` — current user's saved published properties, newest saved first.
- `POST /api/v1/users/me/saved-properties/{propertyId}` — save a published property. Repeating the request is safe and does not create duplicates.
- `DELETE /api/v1/users/me/saved-properties/{propertyId}` — remove a saved property.

## Property enquiries

- `POST /api/v1/properties/{propertyId}/enquiries`
  ```json
  { "message": "Is the apartment still available?" }
  ```
- `GET /api/v1/enquiries/sent` — enquiries sent by the current user.
- `GET /api/v1/enquiries/received` — enquiries for listings owned by the current user.
- `PATCH /api/v1/enquiries/{enquiryId}/respond`
  ```json
  { "response": "Yes, it is available. We can arrange a viewing." }
  ```
- `PATCH /api/v1/enquiries/{enquiryId}/close` — sender closes their enquiry.

Enquiry states: `PENDING`, `RESPONDED`, `CLOSED`. Users cannot enquire about their own properties. Only the listing owner can respond; only the sender can close the enquiry.

## Viewing requests

- `POST /api/v1/properties/{propertyId}/viewing-requests`
  ```json
  {
    "requestedFor": "2027-01-15T10:00:00+03:00",
    "message": "I would like to view the property in the morning."
  }
  ```
- `GET /api/v1/viewing-requests/requested` — requests made by the current user.
- `GET /api/v1/viewing-requests/received` — requests for the current user's listings.
- `PATCH /api/v1/viewing-requests/{viewingId}/accept`
- `PATCH /api/v1/viewing-requests/{viewingId}/decline`
- `PATCH /api/v1/viewing-requests/{viewingId}/complete`
- `PATCH /api/v1/viewing-requests/{viewingId}/cancel`

Accept/decline may optionally include `{ "response": "Please call when you arrive." }`. States: `PENDING`, `ACCEPTED`, `DECLINED`, `CANCELLED`, `COMPLETED`. Requested times must be in the future. Only the listing owner can accept, decline or complete; only the requester can cancel.

## Listing reports

- `POST /api/v1/properties/{propertyId}/reports`
  ```json
  {
    "category": "MISLEADING_INFORMATION",
    "details": "The advertised number of bedrooms does not match the property."
  }
  ```
- `GET /api/v1/reports/mine` — reports submitted by the current user.

Categories: `FRAUD`, `MISLEADING_INFORMATION`, `DUPLICATE`, `UNAVAILABLE`, `OTHER`.

## Admin engagement management

All routes below require `ADMIN`:

- `GET /api/v1/admin/engagement/enquiries?page=0&size=50`
- `GET /api/v1/admin/engagement/viewing-requests?page=0&size=50`
- `GET /api/v1/admin/engagement/reports?status=OPEN&page=0&size=50`
- `PATCH /api/v1/admin/engagement/reports/{reportId}/review`
  ```json
  { "status": "UNDER_REVIEW", "resolutionNote": "Reviewing the listing details." }
  ```

Report states: `OPEN`, `UNDER_REVIEW`, `RESOLVED`, `DISMISSED`. A resolution note is mandatory for `RESOLVED` and `DISMISSED`. The existing property moderation endpoints remain separate; an admin can suspend a reported listing and provide the required moderation reason.

The admin dashboard response now also includes `pendingEnquiries`, `pendingViewingRequests`, and `openReports`.

## Account management

- `GET /api/v1/users/me` — current profile, now including `updatedAt`.
- `PUT /api/v1/users/me` — update first name, last name and phone number (existing endpoint).
- `POST /api/v1/users/me/change-password`
  ```json
  { "currentPassword": "current password", "newPassword": "new password of at least 12 characters" }
  ```
  The new password is checked against the existing BCrypt 72-byte limit.
- `POST /api/v1/users/me/deactivate`
  ```json
  { "currentPassword": "current password" }
  ```
  This soft-deactivates the account. Admin accounts cannot self-deactivate. Inactive users are rejected by the existing JWT filter.

## Database

Migration `V8__add_property_engagement_features.sql` creates saved-property, enquiry, viewing-request and property-report tables with foreign keys, status/category checks, uniqueness rules and lookup indexes. Existing migrations V1–V7 are unchanged.
