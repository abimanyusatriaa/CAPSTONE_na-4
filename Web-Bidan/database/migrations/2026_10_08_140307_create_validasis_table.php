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
        Schema::create('validasis', function (Blueprint $table) {
            $table->id();

            // Pemeriksaan yang divalidasi
            $table->foreignId('pemeriksaan_id')
                ->constrained('pemeriksaans')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            // Bidan yang melakukan validasi
            $table->foreignId('bidan_id')
                ->constrained('users')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            // Hasil validasi
            $table->enum('status', [
                'disetujui',
                'ditolak',
            ]);

            // Catatan dari Bidan
            $table->text('catatan')->nullable();

            // Waktu validasi
            $table->dateTime('tanggal_validasi');

            $table->timestamps();
        });
    }

    /**
     * Reverse the migrations.
     */
    public function down(): void
    {
        Schema::dropIfExists('validasis');
    }
};