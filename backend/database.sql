CREATE DATABASE IF NOT EXISTS fyp_ar_tryon CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fyp_ar_tryon;

CREATE TABLE IF NOT EXISTS admins (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(50)  NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- category decides which body points the garment is pinned to:
--   top    = shoulders -> hips
--   bottom = hips      -> ankles
--   dress  = shoulders -> knees
-- width_scale   : garment width relative to the body width (sleeves/flare need > 1)
-- top_extend    : how far the garment starts ABOVE its top anchor  (fraction of anchor distance)
-- bottom_extend : how far the garment ends BELOW its bottom anchor (fraction of anchor distance)
CREATE TABLE IF NOT EXISTS clothes (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  category      ENUM('top','bottom','dress') NOT NULL,
  image_path    VARCHAR(255) NOT NULL,
  width_scale   DECIMAL(4,2) NOT NULL DEFAULT 1.60,
  top_extend    DECIMAL(4,2) NOT NULL DEFAULT 0.10,
  bottom_extend DECIMAL(4,2) NOT NULL DEFAULT 0.20,
  is_active     TINYINT(1)   NOT NULL DEFAULT 1,
  created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
