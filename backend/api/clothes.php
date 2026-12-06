<?php
require __DIR__ . '/../config.php';

header('Content-Type: application/json; charset=utf-8');

$sql = 'SELECT id, name, category, image_path, width_scale, top_extend, bottom_extend
        FROM clothes WHERE is_active = 1';
$params = [];

$category = $_GET['category'] ?? '';
if (in_array($category, ['top', 'bottom', 'dress'], true)) {
    $sql .= ' AND category = ?';
    $params[] = $category;
}
$sql .= ' ORDER BY id DESC';

try {
    $st = db()->prepare($sql);
    $st->execute($params);
    $base = base_url();

    $out = [];
    foreach ($st->fetchAll() as $r) {
        $out[] = [
            'id'            => (int)$r['id'],
            'name'          => $r['name'],
            'category'      => $r['category'],
            'image_url'     => $base . '/uploads/' . rawurlencode($r['image_path']),
            'width_scale'   => (float)$r['width_scale'],
            'top_extend'    => (float)$r['top_extend'],
            'bottom_extend' => (float)$r['bottom_extend'],
        ];
    }
    echo json_encode(['clothes' => $out]);
} catch (Throwable $ex) {
    http_response_code(500);
    echo json_encode(['error' => 'Server error']);
}
