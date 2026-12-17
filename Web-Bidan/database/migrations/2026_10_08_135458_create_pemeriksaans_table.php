<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    /**
     * Run the migrations.
     */
    public function up(): void
    {
        Schema::create('pemeriksaans', function (Blueprint $table) {
            $table->id();

            // Anak yang diperiksa
            $table->foreignId('anak_id')
                ->constrained('anaks')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            // Kader yang melakukan pemeriksaan
            $table->foreignId('kader_id')
                ->constrained('users')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            // Waktu pemeriksaan
            $table->dateTime('tanggal_pemeriksaan');

            // Data antropometri
            $table->decimal('berat_badan', 5, 2)->nullable();
            $table->decimal('tinggi_badan', 5, 2)->nullable();
            $table->decimal('lingkar_kepala', 5, 2)->nullable();
            $table->decimal('lila', 5, 2)->nullable();

            // Dokumentasi pemeriksaan
            $table->string('foto')->nullable();

            // Lokasi pemeriksaan
            $table->decimal('latitude', 10, 7)->nullable();
            $table->decimal('longitude', 10, 7)->nullable();

            // Status proses pemeriksaan
            $table->enum('status_validasi', [
                'menunggu',
                'disetujui',
                'ditolak'
            ])->default('menunggu');

            $table->timestamps();
        });
    }

    /**
     * Reverse the migrations.
     */
    public function down(): void
    {
        Schema::dropIfExists('pemeriksaans');
    }
};