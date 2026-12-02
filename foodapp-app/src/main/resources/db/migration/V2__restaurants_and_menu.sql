CREATE TABLE restaurants (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  owner_id          BIGINT        NOT NULL,
  name              VARCHAR(150)  NOT NULL,
  description       VARCHAR(500)  NULL,
  cuisine           VARCHAR(100)  NULL,
  address_line      VARCHAR(255)  NOT NULL,
  city              VARCHAR(100)  NOT NULL,
  pincode           VARCHAR(10)   NOT NULL,
  lat               DECIMAL(9,6)  NOT NULL,
  lng               DECIMAL(9,6)  NOT NULL,
  status            VARCHAR(20)   NOT NULL,
  open_time         TIME          NOT NULL,
  close_time        TIME          NOT NULL,
  avg_rating        DECIMAL(2,1)  NOT NULL DEFAULT 0.0,
  rating_count      INT           NOT NULL DEFAULT 0,
  min_order_amount  DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  avg_prep_minutes  INT           NOT NULL DEFAULT 20,
  created_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  INDEX idx_rest_owner (owner_id),
  INDEX idx_rest_status_geo (status, lat, lng),
  INDEX idx_rest_cuisine (cuisine),
  CONSTRAINT fk_rest_owner FOREIGN KEY (owner_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE menu_categories (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  restaurant_id  BIGINT       NOT NULL,
  name           VARCHAR(100) NOT NULL,
  sort_order     INT          NOT NULL DEFAULT 0,
  INDEX idx_cat_rest (restaurant_id, sort_order),
  CONSTRAINT fk_cat_rest FOREIGN KEY (restaurant_id) REFERENCES restaurants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE menu_items (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  restaurant_id  BIGINT        NOT NULL,
  category_id    BIGINT        NOT NULL,
  name           VARCHAR(150)  NOT NULL,
  description    VARCHAR(500)  NULL,
  price          DECIMAL(10,2) NOT NULL,
  is_veg         TINYINT(1)    NOT NULL DEFAULT 1,
  available      TINYINT(1)    NOT NULL DEFAULT 1,
  image_url      VARCHAR(500)  NULL,
  sort_order     INT           NOT NULL DEFAULT 0,
  created_at     DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at     DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  INDEX idx_item_rest (restaurant_id, sort_order),
  INDEX idx_item_cat (category_id),
  CONSTRAINT fk_item_rest FOREIGN KEY (restaurant_id) REFERENCES restaurants(id) ON DELETE CASCADE,
  CONSTRAINT fk_item_cat  FOREIGN KEY (category_id)  REFERENCES menu_categories(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
