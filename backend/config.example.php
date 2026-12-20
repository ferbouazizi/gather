<?php
// Copied to config.local.php by scripts/setup-database.ps1, with a random password.
// config.local.php is in .gitignore: the real password never goes into source control,
// nor into the Android application.
return [
    'db_host' => '127.0.0.1',
    'db_port' => 3306,
    'db_name' => 'gather',
    'db_user' => 'gather_app',
    'db_password' => 'CHANGE_ME',
];
