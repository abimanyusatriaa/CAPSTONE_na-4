<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        // Expand role enum to include 'admin' (khusus MySQL)
        if (DB::getDriverName() === 'mysql') {
            DB::statement("ALTER TABLE users MODIFY COLUMN role ENUM('admin','bidan','kader') NOT NULL DEFAULT 'kader'");
        }

        Schema::table('users', function (Blueprint $table) {
            $table->string('nik', 16)->unique()->nullable()->after('role');
            $table->string('no_telepon')->nullable()->after('nik');
            $table->text('alamat')->nullable()->after('no_telepon');
            $table->enum('status_aktif', ['aktif', 'tidak_aktif'])->default('aktif')->after('alamat');
            $table->string('wilayah_kerja')->nullable()->after('status_aktif');
            $table->date('tanggal_bergabung')->nullable()->after('wilayah_kerja');
        });
    }

    public function down(): void
    {
        Schema::table('users', function (Blueprint $table) {
            $table->dropColumn([
                'nik',
                'no_telepon',
                'alamat',
                'status_aktif',
                'wilayah_kerja',
                'tanggal_bergabung',
            ]);
        });

        // Revert role enum (khusus MySQL)
        if (DB::getDriverName() === 'mysql') {
            DB::statement("ALTER TABLE users MODIFY COLUMN role ENUM('bidan','kader') NOT NULL DEFAULT 'kader'");
        }
    }
};
