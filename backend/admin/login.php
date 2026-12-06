<?php
require __DIR__ . '/_auth.php';

$error = '';
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    csrf_check();
    $st = db()->prepare('SELECT id, password_hash FROM admins WHERE username = ?');
    $st->execute([trim((string)($_POST['username'] ?? ''))]);
    $row = $st->fetch();

    if ($row && password_verify((string)($_POST['password'] ?? ''), $row['password_hash'])) {
        session_regenerate_id(true);
        $_SESSION['admin_id'] = (int)$row['id'];
        header('Location: index.php');
        exit;
    }
    $error = 'Wrong username or password.';
}

page_head('Login', false);
?>
<div class="card" style="max-width:380px;margin:40px auto">
  <h2 style="margin-top:0">Admin login</h2>
  <?php if ($error): ?><div class="err"><?= e($error) ?></div><?php endif; ?>
  <form method="post">
    <input type="hidden" name="csrf" value="<?= e(csrf_token()) ?>">
    <label>Username</label><input name="username" required autofocus>
    <label>Password</label><input name="password" type="password" required>
    <p><button type="submit">Login</button></p>
  </form>
</div>
<?php page_foot(); ?>
