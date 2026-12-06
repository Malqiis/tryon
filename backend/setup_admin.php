<?php
// Run ONCE from the command line to create an admin account:
//   php setup_admin.php admin YourStrongPassword
if (PHP_SAPI !== 'cli') {
    http_response_code(403);
    exit('CLI only.');
}
require __DIR__ . '/config.php';

[$script, $user, $pass] = array_pad($argv, 3, null);
if (!$user || !$pass || strlen($pass) < 8) {
    exit("Usage: php setup_admin.php <username> <password (min 8 chars)>\n");
}

db()->prepare('INSERT INTO admins (username, password_hash) VALUES (?, ?)')
    ->execute([$user, password_hash($pass, PASSWORD_DEFAULT)]);
echo "Admin '$user' created. You can now log in at /admin/login.php\n";
