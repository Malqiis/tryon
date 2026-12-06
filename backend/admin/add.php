<?php
require __DIR__ . '/_auth.php';
require_admin();

$error = '';
$ok = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    csrf_check();

    $name     = trim((string)($_POST['name'] ?? ''));
    $category = (string)($_POST['category'] ?? '');
    $width    = max(0.5, min(3.0, (float)($_POST['width_scale'] ?? 1.6)));
    $topExt   = max(-0.2, min(0.5, (float)($_POST['top_extend'] ?? 0.1)));
    $botExt   = max(-0.2, min(1.5, (float)($_POST['bottom_extend'] ?? 0.2)));
    $f        = $_FILES['image'] ?? null;

    if ($name === '' || mb_strlen($name) > 100) {
        $error = 'Name is required (max 100 characters).';
    } elseif (!in_array($category, ['top', 'bottom', 'dress'], true)) {
        $error = 'Choose a category.';
    } elseif (!$f || $f['error'] !== UPLOAD_ERR_OK) {
        $error = 'Please choose an image to upload.';
    } elseif ($f['size'] > 3 * 1024 * 1024) {
        $error = 'Image is too big (max 3 MB).';
    } else {
        $mime = (new finfo(FILEINFO_MIME_TYPE))->file($f['tmp_name']);
        $ext  = ['image/png' => 'png', 'image/webp' => 'webp'][$mime] ?? null;

        if ($ext === null || @getimagesize($f['tmp_name']) === false) {
            $error = 'Only PNG or WebP images with a transparent background are allowed.';
        } else {
            $file = bin2hex(random_bytes(12)) . '.' . $ext;
            if (move_uploaded_file($f['tmp_name'], __DIR__ . '/../uploads/' . $file)) {
                db()->prepare(
                    'INSERT INTO clothes (name, category, image_path, width_scale, top_extend, bottom_extend)
                     VALUES (?, ?, ?, ?, ?, ?)'
                )->execute([$name, $category, $file, $width, $topExt, $botExt]);
                $ok = 'Added "' . $name . '".';
            } else {
                $error = 'Could not save the file. Check that the uploads/ folder is writable.';
            }
        }
    }
}

page_head('Add clothes');
?>
<div class="card">
  <h2 style="margin-top:0">Add clothes</h2>
  <?php if ($error): ?><div class="err"><?= e($error) ?></div><?php endif; ?>
  <?php if ($ok): ?><div class="ok"><?= e($ok) ?></div><?php endif; ?>

  <form method="post" enctype="multipart/form-data">
    <input type="hidden" name="csrf" value="<?= e(csrf_token()) ?>">

    <label>Name</label>
    <input name="name" maxlength="100" required>

    <label>Category</label>
    <select name="category" id="category" required>
      <option value="top">Top (shirt, baju, jacket)</option>
      <option value="bottom">Bottom (pants, skirt)</option>
      <option value="dress">Dress (shoulders to knees)</option>
    </select>

    <label>Image (PNG/WebP, transparent background)</label>
    <input type="file" name="image" accept="image/png,image/webp" required>
    <div class="hint">
      Front view, garment only, cropped tightly to its edges (no empty margin), no mannequin or person.
      The more tightly it is cropped, the better it lines up with the body.
    </div>

    <label>Width scale</label>
    <input name="width_scale" id="width_scale" type="number" step="0.05" min="0.5" max="3" value="1.60">
    <div class="hint">Garment width vs body width. Short sleeves ~1.6, long sleeves ~1.8, fitted ~1.3.</div>

    <label>Top extend</label>
    <input name="top_extend" id="top_extend" type="number" step="0.01" min="-0.2" max="0.5" value="0.10">
    <div class="hint">How far the garment starts above its top anchor (neckline above shoulders, waistband above hips).</div>

    <label>Bottom extend</label>
    <input name="bottom_extend" id="bottom_extend" type="number" step="0.01" min="-0.2" max="1.5" value="0.20">
    <div class="hint">How far the hem hangs below its bottom anchor (below hips for tops, below knees for dresses, below ankles for pants).</div>

    <p><button type="submit">Upload</button></p>
  </form>
</div>

<script>
// Sensible defaults per category; you can still edit them.
const defaults = { top: [1.60, 0.10, 0.20], bottom: [1.50, 0.06, 0.03], dress: [1.60, 0.10, 0.15] };
document.getElementById('category').addEventListener('change', function () {
  const d = defaults[this.value];
  document.getElementById('width_scale').value = d[0].toFixed(2);
  document.getElementById('top_extend').value = d[1].toFixed(2);
  document.getElementById('bottom_extend').value = d[2].toFixed(2);
});
</script>
<?php page_foot(); ?>
