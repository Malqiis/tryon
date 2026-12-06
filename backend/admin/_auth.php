<?php
require_once __DIR__ . '/../config.php';

if (session_status() === PHP_SESSION_NONE) {
    session_set_cookie_params(['httponly' => true, 'samesite' => 'Lax']);
    session_start();
}

function require_admin(): void
{
    if (empty($_SESSION['admin_id'])) {
        header('Location: login.php');
        exit;
    }
}

function csrf_token(): string
{
    if (empty($_SESSION['csrf'])) {
        $_SESSION['csrf'] = bin2hex(random_bytes(32));
    }
    return $_SESSION['csrf'];
}

function csrf_check(): void
{
    $sent = $_POST['csrf'] ?? '';
    if (!is_string($sent) || !hash_equals($_SESSION['csrf'] ?? '', $sent)) {
        http_response_code(403);
        exit('Invalid request (CSRF).');
    }
}

function page_head(string $title, bool $showNav = true): void
{
    ?><!doctype html>
<html lang="en"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title><?= e($title) ?> - AR Try-On Admin</title>
<style>
  body{font-family:system-ui,Arial,sans-serif;background:#f4f5f7;margin:0;color:#222}
  header{background:#1f2937;color:#fff;padding:12px 20px;display:flex;gap:16px;align-items:center}
  header a{color:#cbd5e1;text-decoration:none} header a:hover{color:#fff}
  header .grow{flex:1;font-weight:600}
  main{max-width:900px;margin:24px auto;padding:0 16px}
  .card{background:#fff;border-radius:10px;padding:20px;box-shadow:0 1px 3px rgba(0,0,0,.1)}
  label{display:block;margin:12px 0 4px;font-weight:600;font-size:14px}
  input,select{width:100%;padding:9px;border:1px solid #cbd5e1;border-radius:6px;box-sizing:border-box}
  button,.btn{background:#2563eb;color:#fff;border:0;border-radius:6px;padding:9px 16px;cursor:pointer;text-decoration:none;display:inline-block;font-size:14px}
  button.danger{background:#dc2626} button.grey{background:#64748b}
  table{width:100%;border-collapse:collapse} th,td{padding:10px;border-bottom:1px solid #e5e7eb;text-align:left;vertical-align:middle}
  img.thumb{width:64px;height:64px;object-fit:contain;background:#eee;border-radius:6px}
  .err{background:#fee2e2;color:#991b1b;padding:10px;border-radius:6px;margin-bottom:12px}
  .ok{background:#dcfce7;color:#166534;padding:10px;border-radius:6px;margin-bottom:12px}
  .hint{font-size:13px;color:#64748b;margin-top:4px}
  form.inline{display:inline}
</style></head><body>
<header>
  <div class="grow">AR Try-On Admin</div>
  <?php if ($showNav): ?>
    <a href="index.php">Clothes</a><a href="add.php">Add clothes</a><a href="logout.php">Logout</a>
  <?php endif; ?>
</header><main>
<?php
}

function page_foot(): void
{
    echo "</main></body></html>";
}
