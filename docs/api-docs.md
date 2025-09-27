# API Documentation - Gami Điểm Danh

## User API

### Create User

**POST** `/users`

**Request Body:**

```json
{
  "username": "hai134",
  "password": "123456"
}
```

**Response:**

```json
{
  "id": 1,
  "username": "hai134",
  "points": 0,
  "createdAt": "2025-09-27T10:00:00"
}
```

---

### Get User Profile

**GET** `/users/{id}`

**Path Params:**

* `id` (Long) – User ID

**Response:**

```json
{
  "id": 1,
  "username": "hai134",
  "points": 50,
  "createdAt": "2025-09-27T10:00:00"
}
```

---

## Points API

### Get Point History

**GET** `/points/history/{userId}?page=0&size=10`

**Path Params:**

* `userId` (Long) – User ID

**Query Params:**

* `page` (int, default = 0)
* `size` (int, default = 10)

**Response:**

```json
{
  "content": [
    {
      "id": 1,
      "changeType": "ADD",
      "points": 10,
      "description": "Điểm danh ngày 1",
      "createdAt": "2025-09-27T09:30:00"
    },
    {
      "id": 2,
      "changeType": "DEDUCT",
      "points": -5,
      "description": "Phạt vi phạm",
      "createdAt": "2025-09-27T09:35:00"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 10
  },
  "totalPages": 1,
  "totalElements": 2
}
```

---

### Deduct Points

**POST** `/points/{userId}/deduct`

**Path Params:**

* `userId` (Long) – User ID

**Request Body:**

```json
{
  "points": 5,
  "reason": "Phạt trễ giờ"
}
```

**Response:**

```json
"Đã trừ điểm thành công!"
```

---

## Attendance API

### Get Attendance Status

**GET** `/attendance/{userId}`

**Path Params:**

* `userId` (Long) – User ID

**Response:**

```json
[
  {
    "day": 1,
    "checked": true,
    "pointsForDay": 1
  },
  {
    "day": 2,
    "checked": false,
    "pointsForDay": 2
  },
  {
    "day": 3,
    "checked": true,
    "pointsForDay": 2
  }
]
```

---

### Check-in

**POST** `/attendance/{userId}/checkin`

**Path Params:**

* `userId` (Long) – User ID

**Response:**

```json
"Check-in thành công!"
```

---