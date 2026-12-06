<?php
require __DIR__ . '/_auth.php';
require_admin();

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    csrf_check();
    $id = (int)($_POST['id'] ?? 0);
    $action = $_POST['action'] ?? '';

    if ($action === 'delete' && $id > 0) {
        $st = db()->prepare('SELECT image_path FROM clothes WHERE id = ?');
        $st->execute([$id]);
        if ($row = $st->fetch()) {
            db()->prepare('DELETE FROM clothes WHERE id = ?')->execute([$id]);
            $file = __DIR__ . '/../uploads/' . basename($row['image_path']);
            if (is_file($file)) {
                unlink($file);
            }
        }
    } elseif ($action === 'toggle' && $id > 0) {
        db()->prepare('UPDATE clothes SET is_active = 1 - is_active WHERE id = ?')->execute([$id]);
    }
    header('Location: index.php');
    exit;
}

$rows = db()->query('SELECT * FROM clothes ORDER BY id DESC')->fetchAll();

page_head('Clothes');
?>
<div class="card">
  <h2 style="margin-top:0">Clothes (<?= count($rows) ?>)</h2>
  <?php if (!$rows): ?>
    <p>No clothes yet. <a href="add.php">Add the first one</a>.</p>
  <?php else: ?>
  <table>
    <tr><th>Image</th><th>Name</th><th>Category</th><th>Fit (w / top / bottom)</th><th>Status</th><th></th></tr>
    <?php foreach ($rows as $r): ?>
    <tr>
      <td><img class="thumb" src="../uploads/<?= e(rawurlencode($r['image_path'])) ?>" alt=""></td>
      <td><?= e($r['name']) ?></td>
      <td><?= e($r['category']) ?></td>
      <td><?= e($r['width_scale']) ?> / <?= e($r['top_extend']) ?> / <?= e($r['bottom_extend']) ?></td>
      <td><?= $r['is_active'] ? 'Visible' : 'Hidden' ?></td>
      <td>
        <form class="inline" method="post">
          <input type="hidden" name="csrf" value="<?= e(csrf_token()) ?>">
          <input type="hidden" name="id" value="<?= (int)$r['id'] ?>">
          <button class="grey" name="action" value="toggle">Show/Hide</button>
          <button class="danger" name="action" value="delete" onclick="return confirm('Delete this item?')">Delete</button>
        </form>
      </td>
    </tr>
    <?php endforeach; ?>
  </table>
  <?php endif; ?>
</div>
<?php page_foot(); ?>
