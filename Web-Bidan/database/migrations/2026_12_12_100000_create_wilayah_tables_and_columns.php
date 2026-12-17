<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        // 1. Tabel master kalurahans
        Schema::create('kalurahans', function (Blueprint $table) {
            $table->id();
            $table->string('nama')->unique();
            $table->enum('mode_posyandu', ['bebas', 'terikat_dusun'])->default('bebas');
            $table->timestamps();
        });

        // 2. Tabel master dusuns
        Schema::create('dusuns', function (Blueprint $table) {
            $table->id();
            $table->foreignId('kalurahan_id')
                ->constrained('kalurahans')
                ->cascadeOnUpdate()
                ->restrictOnDelete();
            $table->string('nama');
            $table->timestamps();

            $table->unique(['kalurahan_id', 'nama'], 'dusuns_kalurahan_nama_unique');
        });

        // 3. Tambah kolom kalurahan_id & keterangan_wilayah pada posyandus
        Schema::table('posyandus', function (Blueprint $table) {
            $table->foreignId('kalurahan_id')
                ->nullable()
                ->after('id')
                ->constrained('kalurahans')
                ->cascadeOnUpdate()
                ->restrictOnDelete();
            $table->string('keterangan_wilayah')->nullable()->after('nama_posyandu');

            $table->unique(['kalurahan_id', 'nama_posyandu'], 'posyandus_kalurahan_nama_unique');
        });

        // 4. Tabel pivot dusun_posyandu
        Schema::create('dusun_posyandu', function (Blueprint $table) {
            $table->id();
            $table->foreignId('dusun_id')
                ->constrained('dusuns')
                ->cascadeOnUpdate()
                ->cascadeOnDelete();
            $table->foreignId('posyandu_id')
                ->constrained('posyandus')
                ->cascadeOnUpdate()
                ->cascadeOnDelete();
            $table->timestamps();

            $table->unique(['dusun_id', 'posyandu_id'], 'dusun_posyandu_unique');
        });

        // 5. Tambah kolom dusun_id nullable pada anaks
        Schema::table('anaks', function (Blueprint $table) {
            $table->foreignId('dusun_id')
                ->nullable()
                ->after('posyandu_id')
                ->constrained('dusuns')
                ->cascadeOnUpdate()
                ->restrictOnDelete();
        });
    }

    public function down(): void
    {
        Schema::table('anaks', function (Blueprint $table) {
            $table->dropForeign(['dusun_id']);
            $table->dropColumn('dusun_id');
        });

        Schema::dropIfExists('dusun_posyandu');

        Schema::table('posyandus', function (Blueprint $table) {
            $table->dropUnique('posyandus_kalurahan_nama_unique');
            $table->dropForeign(['kalurahan_id']);
            $table->dropColumn(['kalurahan_id', 'keterangan_wilayah']);
        });

        Schema::dropIfExists('dusuns');
        Schema::dropIfExists('kalurahans');
    }
};
