# DB Change List for Mobile Project

## 1. Database Context

Project Mobile sử dụng mô hình dữ liệu 2 tầng:

```txt
MongoDB
- Database nghiệp vụ chính
- Truy cập thông qua NestJS REST API
- Là trọng tâm của ERD

Firebase Firestore
- Chỉ dùng cho realtime nhỏ/mobile-native support
- Ví dụ: online status, notification listener, last_seen
- Không phải trọng tâm của ERD chính
```

Vì vậy, Conceptual ERD trong task này chỉ tập trung vào **MongoDB**.

---

## 2. Existing Schemas Reviewed

### 2.1 User Schema

Dựa trên `user.schema.ts`, collection `users` hiện tại lưu thông tin người dùng.

| Field | Type | Ghi chú |
|---|---|---|
| `name` | String | Tên người dùng |
| `username` | String | Tên đăng nhập, unique |
| `email` | String | Email, unique |
| `password` | String | Mật khẩu |
| `phone` | String | Số điện thoại |
| `role` | Enum | `FINDER`, `ADMIN`, `USER` |
| `status` | Enum | `ACTIVE`, `INACTIVE`, `BANNED` |
| `warning_count` | Number | Số lần cảnh báo |
| `created_at` | Date | Ngày tạo |
| `updated_at` | Date | Ngày cập nhật |

### Design Decision

Theo quyết định thiết kế mới:

```txt
User schema giữ nguyên.
Không thêm subscription_tier vào users.
Không thêm subscription_expires_at vào users.
```

Lý do: thông tin subscription của user sẽ được chuẩn hóa sang collection trung gian `user_subscriptions`.

---

### 2.2 Post Schema

Dựa trên `post.schema.ts`, collection `posts` là collection trung tâm của nghiệp vụ Lost & Found.

| Field | Type | Ghi chú |
|---|---|---|
| `post_type` | Enum | `LOST`, `FOUND` |
| `title` | String | Tiêu đề bài đăng |
| `description` | String | Mô tả |
| `status` | Enum | 7 trạng thái bài đăng |
| `active_claim_count` | Number | Số claim đang hoạt động |
| `dedupe_hash` | String/null | Hash chống trùng lặp |
| `scoring_value` | Number/null | Điểm phục vụ matching |
| `approved_at` | Date/null | Thời điểm duyệt |
| `reject_reason` | String/null | Lý do từ chối |
| `archived_reason` | String/null | Lý do lưu trữ |
| `created_by_user_id` | ObjectId | User tạo bài |
| `approved_by_user_id` | ObjectId/null | Admin duyệt bài |
| `category` | String | Danh mục đồ vật |
| `location` | Object | Vị trí |
| `metadata` | Object | Thuộc tính mở rộng |
| `images` | String[] | URL ảnh |
| `image_public_ids` | String[] | Public ID ảnh |
| `is_match_scored` | Boolean | Đã tính matching hay chưa |

### Ghi chú quan trọng

Field `posts.category` sẽ được dùng để liên kết logic với `affiliate_suggestions`.

Ví dụ:

```txt
Post category = "Phone"
-> lấy affiliate_suggestions có category = "Phone"
-> hiển thị sản phẩm gợi ý tương tự trong Marketplace
```

---

## 3. Required DB Changes

Theo scope Mobile mới, cần thêm các collection sau:

```txt
1. subscriptions
2. user_subscriptions
3. affiliate_suggestions
```

Trong đó:

| Collection | Vai trò |
|---|---|
| `subscriptions` | Lưu thông tin các gói Free / Pro / Premium |
| `user_subscriptions` | Lưu lịch sử user đăng ký gói nào, bắt đầu khi nào, hết hạn khi nào |
| `affiliate_suggestions` | Lưu sản phẩm gợi ý mua lại theo category |

---

## 4. New Collection: `subscriptions`

### Vai trò

`subscriptions` là collection lưu **định nghĩa các gói thành viên**.

Collection này không lưu user cụ thể, mà chỉ lưu thông tin gói.

Ví dụ các gói:

```txt
FREE
PRO
PREMIUM
```

### Fields đề xuất

| Field | Type | Ghi chú |
|---|---|---|
| `_id` | ObjectId | ID gói |
| `tier` | Enum String | `FREE`, `PRO`, `PREMIUM` |
| `name` | String | Tên gói |
| `description` | String | Mô tả gói |
| `price` | Number | Giá gói, mock payment |
| `claim_slot_limit` | Number | Số claim slot được phép |
| `priority_level` | Number | Mức ưu tiên bài đăng |
| `duration_days` | Number/null | Thời hạn gói |
| `is_active` | Boolean | Gói còn được bán hay không |
| `created_at` | Date | Ngày tạo |
| `updated_at` | Date | Ngày cập nhật |

### Ví dụ document

```json
{
  "_id": "sub_pro",
  "tier": "PRO",
  "name": "Pro Plan",
  "description": "Gói Pro mở rộng số lượt claim và tăng độ ưu tiên bài đăng.",
  "price": 49000,
  "claim_slot_limit": 10,
  "priority_level": 1,
  "duration_days": 30,
  "is_active": true,
  "created_at": "2026-05-20T00:00:00.000Z",
  "updated_at": "2026-05-20T00:00:00.000Z"
}
```

---

## 5. New Collection: `user_subscriptions`

### Vai trò

`user_subscriptions` là collection trung gian lưu **lịch sử đăng ký gói của user**.

Collection này giải quyết câu hỏi:

```txt
User nào đăng ký gói nào?
Bắt đầu ngày nào?
Hết hạn ngày nào?
Trạng thái hiện tại là gì?
Thanh toán mock thành công chưa?
```

### Fields đề xuất

| Field | Type | Ghi chú |
|---|---|---|
| `_id` | ObjectId | ID record |
| `user_id` | ObjectId ref users | Người dùng đăng ký |
| `subscription_id` | ObjectId ref subscriptions | Gói được đăng ký |
| `start_date` | Date | Ngày bắt đầu |
| `expire_date` | Date/null | Ngày hết hạn |
| `status` | Enum String | `ACTIVE`, `EXPIRED`, `CANCELLED` |
| `payment_method` | String | Ví dụ `MOCK` |
| `payment_status` | Enum String | `PENDING`, `PAID`, `FAILED` |
| `purchased_at` | Date | Ngày mua |
| `created_at` | Date | Ngày tạo |
| `updated_at` | Date | Ngày cập nhật |

### Ví dụ document

```json
{
  "_id": "user_sub_001",
  "user_id": "user_001",
  "subscription_id": "sub_pro",
  "start_date": "2026-05-20T00:00:00.000Z",
  "expire_date": "2026-06-20T00:00:00.000Z",
  "status": "ACTIVE",
  "payment_method": "MOCK",
  "payment_status": "PAID",
  "purchased_at": "2026-05-20T00:00:00.000Z",
  "created_at": "2026-05-20T00:00:00.000Z",
  "updated_at": "2026-05-20T00:00:00.000Z"
}
```

### Quan hệ

```txt
USERS 1 --- N USER_SUBSCRIPTIONS
SUBSCRIPTIONS 1 --- N USER_SUBSCRIPTIONS
```

Ý nghĩa:

```txt
Một user có thể đăng ký nhiều gói theo thời gian.
Một gói subscription có thể được nhiều user đăng ký.
```

---

## 6. New Collection: `affiliate_suggestions`

### Vai trò

`affiliate_suggestions` lưu các sản phẩm gợi ý mua lại trong Marketplace/Affiliate Suggest.

Collection này không phải bài LOST/FOUND. Nó là dữ liệu thương mại.

Ví dụ:

```txt
User mất điện thoại
-> post.category = "Phone"
-> hệ thống gợi ý sản phẩm trong affiliate_suggestions có category = "Phone"
```

### Fields đề xuất

| Field | Type | Ghi chú |
|---|---|---|
| `_id` | ObjectId | ID sản phẩm gợi ý |
| `title` | String | Tên sản phẩm |
| `description` | String | Mô tả ngắn |
| `category` | String | Category dùng để match với `posts.category` |
| `image_url` | String | URL ảnh sản phẩm |
| `affiliate_url` | String | Link mua hàng / affiliate |
| `price` | Number | Giá tham khảo |
| `provider` | String | Shopee, Lazada, Tiki, Mock... |
| `is_active` | Boolean | Admin bật/tắt sản phẩm |
| `created_by_user_id` | ObjectId ref users | Admin tạo/cấu hình |
| `related_post_id` | ObjectId ref posts/null | Bài đăng nguồn nếu có |
| `created_at` | Date | Ngày tạo |
| `updated_at` | Date | Ngày cập nhật |

### Ví dụ document

```json
{
  "_id": "aff_001",
  "title": "Ốp lưng iPhone màu đen",
  "description": "Sản phẩm gợi ý cho danh mục điện thoại.",
  "category": "Phone",
  "image_url": "https://example.com/iphone-case.jpg",
  "affiliate_url": "https://shopee.vn/example-affiliate-link",
  "price": 99000,
  "provider": "Shopee",
  "is_active": true,
  "created_by_user_id": "admin_001",
  "related_post_id": null,
  "created_at": "2026-05-20T00:00:00.000Z",
  "updated_at": "2026-05-20T00:00:00.000Z"
}
```

### Quan hệ logic

```txt
POSTS.category --- AFFILIATE_SUGGESTIONS.category
```

Đây là quan hệ logic theo category, không nhất thiết là FK cứng.

---

## 7. Conceptual ERD

```mermaid
erDiagram
    USERS ||--o{ POSTS : creates
    USERS ||--o{ USER_SUBSCRIPTIONS : registers
    SUBSCRIPTIONS ||--o{ USER_SUBSCRIPTIONS : selected_plan

    USERS ||--o{ CLAIMS : submits
    POSTS ||--o{ CLAIMS : receives

    POSTS ||--o{ POST_IMAGES : has
    POSTS ||--o{ POST_REVIEWS : reviewed_by_admin
    POSTS ||--o{ MODERATION_RUNS : checked_by
    MODERATION_RUNS ||--o{ MODERATION_FINDINGS : produces

    POSTS ||--o{ MATCHES : participates
    USERS ||--o{ AUDIT_LOGS : performs

    USERS ||--o{ AFFILIATE_SUGGESTIONS : configures
    POSTS }o--o{ AFFILIATE_SUGGESTIONS : suggested_by_category

    USERS {
        ObjectId _id
        String name
        String username
        String email
        String password
        String phone
        String role
        String status
        Number warning_count
        Date created_at
        Date updated_at
    }

    POSTS {
        ObjectId _id
        String post_type
        String title
        String description
        String status
        Number active_claim_count
        String category
        Object location
        Object metadata
        String[] images
        Boolean is_match_scored
        ObjectId created_by_user_id
        ObjectId approved_by_user_id
        Date approved_at
    }

    SUBSCRIPTIONS {
        ObjectId _id
        String tier
        String name
        String description
        Number price
        Number claim_slot_limit
        Number priority_level
        Number duration_days
        Boolean is_active
        Date created_at
        Date updated_at
    }

    USER_SUBSCRIPTIONS {
        ObjectId _id
        ObjectId user_id
        ObjectId subscription_id
        Date start_date
        Date expire_date
        String status
        String payment_method
        String payment_status
        Date purchased_at
        Date created_at
        Date updated_at
    }

    AFFILIATE_SUGGESTIONS {
        ObjectId _id
        String title
        String description
        String category
        String image_url
        String affiliate_url
        Number price
        String provider
        Boolean is_active
        ObjectId created_by_user_id
        ObjectId related_post_id
        Date created_at
        Date updated_at
    }
```

---

## 8. Summary of DB Changes

| Loại thay đổi | Nội dung |
|---|---|
| Giữ nguyên | `users` schema |
| Giữ nguyên | `posts` schema |
| Thêm mới | `subscriptions` |
| Thêm mới | `user_subscriptions` |
| Thêm mới | `affiliate_suggestions` |
| Không đưa vào ERD chính | Firebase Firestore |
| Không thuộc scope mới | Bounty/Escrow |
| Không thuộc scope mới | Dispute Resolution |
| Không thuộc scope mới | Admin panel trong mobile |

---

## 9. Notes for `init-db.js`

Khi cập nhật `init-db.js`, cần thêm validator và indexes cho 3 collection mới.

### Index đề xuất

```js
// SUBSCRIPTIONS
await db.collection("subscriptions").createIndex({ tier: 1 }, { unique: true });
await db.collection("subscriptions").createIndex({ is_active: 1 });

// USER_SUBSCRIPTIONS
await db.collection("user_subscriptions").createIndex({ user_id: 1, created_at: -1 });
await db.collection("user_subscriptions").createIndex({ subscription_id: 1 });
await db.collection("user_subscriptions").createIndex({ user_id: 1, status: 1 });

// Đảm bảo mỗi user chỉ có 1 gói ACTIVE tại một thời điểm
await db.collection("user_subscriptions").createIndex(
  { user_id: 1 },
  {
    unique: true,
    partialFilterExpression: { status: "ACTIVE" }
  }
);

// AFFILIATE_SUGGESTIONS
await db.collection("affiliate_suggestions").createIndex({ category: 1, is_active: 1 });
await db.collection("affiliate_suggestions").createIndex({ created_by_user_id: 1, created_at: -1 });
await db.collection("affiliate_suggestions").createIndex({ related_post_id: 1 });
```

---

## 10. Consistency Notes

Có một số điểm cần lưu ý giữa `schema.ts` và `init-db.js` hiện tại:

```txt
1. user.schema.ts role:
   FINDER / ADMIN / USER

   init-db.js role:
   ADMIN / OWNER / FINDER

=> Cần thống nhất lại role enum.

2. user.schema.ts status:
   ACTIVE / INACTIVE / BANNED

   init-db.js status:
   ACTIVE / BANNED

=> Cần thống nhất lại status enum.

3. @Schema({ timestamps: true }) thường sinh createdAt / updatedAt,
   nhưng init-db.js đang dùng created_at / updated_at.

=> Cần thống nhất naming convention trước khi migration thật.
```

---

## 11. Conclusion

Thiết kế DB mới giữ nguyên `users` và `posts`, đồng thời bổ sung 3 collection để phục vụ scope Mobile mới:

```txt
subscriptions
-> lưu thông tin gói Free / Pro / Premium

user_subscriptions
-> lưu lịch sử user đăng ký gói, ngày bắt đầu, ngày hết hạn, trạng thái thanh toán

affiliate_suggestions
-> lưu sản phẩm gợi ý mua lại theo category
```

Cách thiết kế này giúp ERD rõ ràng hơn, tránh nhét dữ liệu subscription trực tiếp vào `users`, đồng thời vẫn hỗ trợ đầy đủ tính năng Subscription và Affiliate Suggest của mobile app.