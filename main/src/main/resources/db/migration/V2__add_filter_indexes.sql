-- Индексы под фильтры REST: /products/name|category|price|createdAt
-- и /reviews/author|text|createdAt|product/{id}.

CREATE INDEX idx_products_name ON products (name);
CREATE INDEX idx_products_category ON products (category);
CREATE INDEX idx_products_price ON products (price);
CREATE INDEX idx_products_created_at ON products (created_at);

CREATE INDEX idx_reviews_author ON reviews (author);
CREATE INDEX idx_reviews_text ON reviews (text);
CREATE INDEX idx_reviews_created_at ON reviews (created_at);
CREATE INDEX idx_reviews_product_id ON reviews (product_id);
