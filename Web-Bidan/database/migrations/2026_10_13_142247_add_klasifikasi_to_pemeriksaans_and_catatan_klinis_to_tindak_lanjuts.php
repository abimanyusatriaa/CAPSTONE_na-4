<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;
use Illuminate\Support\Facades\DB;

return new class extends Migration
{
    public function up(): void
    {
        // Add klasifikasi_kondisi to pemeriksaans
        Schema::table('pemeriksaans', function (Blueprint $table) {
            $table->enum('klasifikasi_kondisi', [
                'normal',
                'dalam_pemantauan',
                'berisiko',
            ])->nullable()->after('status_validasi');
        });

        // Add catatan_klinis to tindak_lanjuts
        Schema::table('tindak_lanjuts', function (Blueprint $table) {
            $table->text('catatan_klinis')->nullable()->after('keterangan');
        });

        // Expand jenis_tindak_lanjut enum on tindak_lanjuts (khusus MySQL; SQLite sudah memakai TEXT)
        if (DB::getDriverName() === 'mysql') {
            DB::statement("ALTER TABLE tindak_lanjuts MODIFY COLUMN jenis_tindak_lanjut ENUM(
                'pemantauan',
                'kunjungan_ulang',
                'rujukan',
                'edukasi',
                'Pemberian PMT',
                'Konseling Gizi',
                'Rujukan Puskesmas',
                'Rujukan RS',
                'Pemantauan Rutin',
                'Lainnya'
            ) NOT NULL");
        }
    }

    public function down(): void
    {
        Schema::table('pemeriksaans', function (Blueprint $table) {
            $table->dropColumn('klasifikasi_kondisi');
        });

        Schema::table('tindak_lanjuts', function (Blueprint $table) {
            $table->dropColumn('catatan_klinis');
        });

        if (DB::getDriverName() === 'mysql') {
            DB::statement("ALTER TABLE tindak_lanjuts MODIFY COLUMN jenis_tindak_lanjut ENUM(
                'pemantauan',
                'kunjungan_ulang',
                'rujukan',
                'edukasi'
            ) NOT NULL");
        }
    }
};
