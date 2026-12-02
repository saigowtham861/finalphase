CREATE TABLE coupons (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  code            VARCHAR(30)   NOT NULL,
  description     VARCHAR(255)  NULL,
  coupon_type     VARCHAR(10)   NOT NULL,
  discount_value  DECIMAL(10,2) NOT NULL,
  min_order       DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  max_discount    DECIMAL(10,2) NULL,
  usage_limit     INT           NULL,
  used_count      INT           NOT NULL DEFAULT 0,
  per_user_limit  INT           NOT NULL DEFAULT 1,
  valid_from      DATETIME(6)   NULL,
  valid_to        DATETIME(6)   NULL,
  active          TINYINT(1)    NOT NULL DEFAULT 1,
  created_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uk_coupon_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE orders (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id          BIGINT        NOT NULL,
  restaurant_id    BIGINT        NOT NULL,
  address_id       BIGINT        NOT NULL,
  delivery_address VARCHAR(600)  NOT NULL,
  delivery_lat     DECIMAL(9,6)  NOT NULL,
  delivery_lng     DECIMAL(9,6)  NOT NULL,
  status           VARCHAR(30)   NOT NULL,
  payment_method   VARCHAR(10)   NOT NULL,
  subtotal         DECIMAL(10,2) NOT NULL,
  tax              DECIMAL(10,2) NOT NULL,
  delivery_fee     DECIMAL(10,2) NOT NULL,
  discount         DECIMAL(10,2) NOT NULL,
  total            DECIMAL(10,2) NOT NULL,
  coupon_id        BIGINT        NULL,
  coupon_code      VARCHAR(30)   NULL,
  idempotency_key  VARCHAR(64)   NULL,
  version          INT           NOT NULL DEFAULT 0,
  created_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uk_orders_idem UNIQUE (user_id, idempotency_key),
  INDEX idx_orders_user (user_id, id),
  INDEX idx_orders_rest_status (restaurant_id, status),
  INDEX idx_orders_status (status),
  CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_orders_rest FOREIGN KEY (restaurant_id) REFERENCES restaurants(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE order_items (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id    BIGINT        NOT NULL,
  item_id     BIGINT        NOT NULL,
  name        VARCHAR(150)  NOT NULL,
  price       DECIMAL(10,2) NOT NULL,
  quantity    INT           NOT NULL,
  line_total  DECIMAL(10,2) NOT NULL,
  is_veg      TINYINT(1)    NOT NULL DEFAULT 1,
  INDEX idx_oi_order (order_id),
  CONSTRAINT fk_oi_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE order_status_history (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id     BIGINT       NOT NULL,
  from_status  VARCHAR(30)  NULL,
  to_status    VARCHAR(30)  NOT NULL,
  actor        VARCHAR(20)  NOT NULL,
  actor_id     BIGINT       NULL,
  note         VARCHAR(255) NULL,
  created_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  INDEX idx_osh_order (order_id),
  CONSTRAINT fk_osh_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payments (
  id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id              BIGINT        NOT NULL,
  provider              VARCHAR(20)   NOT NULL,
  provider_order_id     VARCHAR(100)  NULL,
  provider_payment_id   VARCHAR(100)  NULL,
  method                VARCHAR(10)   NOT NULL,
  status                VARCHAR(15)   NOT NULL,
  amount                DECIMAL(10,2) NOT NULL,
  created_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uk_pay_order UNIQUE (order_id),
  INDEX idx_pay_provider_order (provider_order_id),
  CONSTRAINT fk_pay_order FOREIGN KEY (order_id) REFERENCES orders(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reviews (
  id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id           BIGINT       NOT NULL,
  user_id            BIGINT       NOT NULL,
  restaurant_id      BIGINT       NOT NULL,
  restaurant_rating  INT          NOT NULL,
  delivery_rating    INT          NULL,
  comment            VARCHAR(500) NULL,
  created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uk_review_order UNIQUE (order_id),
  INDEX idx_review_rest (restaurant_id, id),
  CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES orders(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT        NOT NULL,
  title       VARCHAR(150)  NOT NULL,
  body        VARCHAR(500)  NOT NULL,
  type        VARCHAR(30)   NOT NULL,
  order_id    BIGINT        NULL,
  is_read     TINYINT(1)    NOT NULL DEFAULT 0,
  created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  INDEX idx_notif_user (user_id, id),
  CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Sample coupons
INSERT INTO coupons (code, description, coupon_type, discount_value, min_order, max_discount, usage_limit, per_user_limit)
VALUES ('WELCOME50', '50% off up to Rs.100 on orders above Rs.199', 'PERCENT', 50.00, 199.00, 100.00, 1000, 1),
       ('FLAT30', 'Flat Rs.30 off on orders above Rs.249', 'FLAT', 30.00, 249.00, NULL, NULL, 5);
