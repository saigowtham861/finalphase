CREATE TABLE delivery_partners (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT       NOT NULL,
  vehicle_type    VARCHAR(20)  NOT NULL,
  vehicle_number  VARCHAR(20)  NOT NULL,
  status          VARCHAR(10)  NOT NULL DEFAULT 'OFFLINE',
  last_lat        DECIMAL(9,6) NULL,
  last_lng        DECIMAL(9,6) NULL,
  last_seen       DATETIME(6)  NULL,
  created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uk_partner_user UNIQUE (user_id),
  CONSTRAINT fk_partner_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE deliveries (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id            BIGINT        NOT NULL,
  partner_id          BIGINT        NULL,
  status              VARCHAR(15)   NOT NULL,
  offered_partner_id  BIGINT        NULL,
  offered_at          DATETIME(6)   NULL,
  tried_partners      VARCHAR(500)  NULL,
  pickup_lat          DECIMAL(9,6)  NOT NULL,
  pickup_lng          DECIMAL(9,6)  NOT NULL,
  drop_lat            DECIMAL(9,6)  NOT NULL,
  drop_lng            DECIMAL(9,6)  NOT NULL,
  delivery_fee        DECIMAL(10,2) NOT NULL,
  assigned_at         DATETIME(6)   NULL,
  picked_at           DATETIME(6)   NULL,
  delivered_at        DATETIME(6)   NULL,
  version             INT           NOT NULL DEFAULT 0,
  created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT uk_delivery_order UNIQUE (order_id),
  INDEX idx_delivery_status (status),
  INDEX idx_delivery_partner (partner_id, status),
  CONSTRAINT fk_delivery_order FOREIGN KEY (order_id) REFERENCES orders(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
